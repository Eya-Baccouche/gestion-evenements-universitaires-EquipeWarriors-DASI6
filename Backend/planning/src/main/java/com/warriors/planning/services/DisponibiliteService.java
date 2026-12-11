package com.warriors.planning.services;

import com.warriors.planning.dto.DisponibiliteDTO;
import com.warriors.planning.dto.Mapper;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.entities.Salle;
import com.warriors.planning.entities.StatutSalle;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Flux REST 1 : le service Evenements verifie qu'une salle est 100% libre sur un intervalle. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DisponibiliteService {

    private final SalleRepository salleRepository;
    private final ReservationSalleRepository reservationRepository;

    /**
     * @param evenementId facultatif : ignore les reservations de cet evenement (cas d'une modification
     *                    d'evenement, pour qu'il ne soit pas en conflit avec son propre verrou).
     */
    public DisponibiliteDTO verifier(Long salleId, LocalDateTime debut, LocalDateTime fin, Long evenementId) {
        if (!fin.isAfter(debut)) {
            throw new BusinessException("La date de fin doit être après la date de début");
        }
        Salle salle = salleRepository.findById(salleId)
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable (id=" + salleId + ")"));

        if (salle.getStatut() != StatutSalle.DISPONIBLE) {
            return new DisponibiliteDTO(salle.getId(), salle.getNom(), false, debut, fin,
                    "La salle n'est pas réservable (statut : " + salle.getStatut() + ")", List.of());
        }

        List<ReservationDTO> conflits = reservationRepository
                .findPlanningSalle(salleId, debut.toLocalDate(), fin.toLocalDate(), ReservationService.ACTIFS)
                .stream()
                .filter(r -> evenementId == null || !evenementId.equals(r.getEvenementId()))
                .filter(r -> LocalDateTime.of(r.getDateReservation(), r.getHeureDebut()).isBefore(fin)
                        && LocalDateTime.of(r.getDateReservation(), r.getHeureFin()).isAfter(debut))
                .map(Mapper::toDTO)
                .toList();

        String message = conflits.isEmpty()
                ? "Salle libre sur tout l'intervalle"
                : "Conflit : " + conflits.size() + " réservation(s) active(s) sur cet intervalle";
        return new DisponibiliteDTO(salle.getId(), salle.getNom(), conflits.isEmpty(), debut, fin, message, conflits);
    }
}
