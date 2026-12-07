package com.warriors.planning.services;

import com.warriors.planning.dto.OccupationSalleDTO;
import com.warriors.planning.dto.StatistiqueDTO;
import com.warriors.planning.entities.ReservationSalle;
import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.StatutReservation;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * R-A6 : statistiques d'occupation.
 * Taux d'occupation d'une salle = heures des reservations CONFIRMEES / heures disponibles,
 * avec 10 heures disponibles par jour (08h-18h) sur la periode demandee (mois en cours par defaut).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatistiqueService {

    private static final double HEURES_PAR_JOUR = 10.0;

    private final ReservationSalleRepository reservationRepository;
    private final SalleRepository salleRepository;

    public StatistiqueDTO getStatistiques(LocalDate dateDebut, LocalDate dateFin) {
        LocalDate debut = dateDebut != null ? dateDebut : LocalDate.now().withDayOfMonth(1);
        LocalDate fin = dateFin != null ? dateFin : debut.with(TemporalAdjusters.lastDayOfMonth());
        if (fin.isBefore(debut)) {
            throw new BusinessException("La date de fin doit être après la date de début");
        }

        List<ReservationSalle> periode = reservationRepository.findAllDetails().stream()
                .filter(r -> !r.getDateReservation().isBefore(debut) && !r.getDateReservation().isAfter(fin))
                .toList();

        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutReservation s : StatutReservation.values()) {
            parStatut.put(s.name(), periode.stream().filter(r -> r.getStatut() == s).count());
        }

        Map<Long, Double> heuresParSalle = new HashMap<>();
        for (ReservationSalle r : periode) {
            if (r.getStatut() == StatutReservation.CONFIRMEE) {
                double heures = Duration.between(r.getHeureDebut(), r.getHeureFin()).toMinutes() / 60.0;
                heuresParSalle.merge(r.getSalle().getId(), heures, Double::sum);
            }
        }

        double heuresDisponibles = (ChronoUnit.DAYS.between(debut, fin) + 1) * HEURES_PAR_JOUR;
        List<OccupationSalleDTO> occupation = new ArrayList<>();
        for (Salle s : salleRepository.findAllAvecBatiment()) {
            double heures = heuresParSalle.getOrDefault(s.getId(), 0.0);
            double taux = Math.min(100.0, heures / heuresDisponibles * 100.0);
            occupation.add(new OccupationSalleDTO(s.getId(), s.getNom(), s.getBatiment().getNom(),
                    arrondi(heures), arrondi(taux)));
        }
        occupation.sort(Comparator.comparingDouble(OccupationSalleDTO::tauxOccupation).reversed()
                .thenComparing(OccupationSalleDTO::salleNom));

        List<OccupationSalleDTO> top5 = occupation.stream().limit(5).toList();
        return new StatistiqueDTO(debut, fin, periode.size(), parStatut, occupation, top5);
    }

    private double arrondi(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
