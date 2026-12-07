package com.warriors.planning.services;

import com.warriors.planning.dto.Mapper;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.dto.SalleDTO;
import com.warriors.planning.entities.*;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.repositories.BatimentRepository;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

/** R-A1, R-A2, R-A7 (admin) et R-O5, R-O6 (organisateur). */
@Service
@RequiredArgsConstructor
@Transactional
public class SalleService {

    private static final Comparator<Salle> PAR_BATIMENT_PUIS_NOM =
            Comparator.comparing((Salle s) -> s.getBatiment().getNom().toLowerCase())
                    .thenComparing(s -> s.getNom().toLowerCase());

    private final SalleRepository salleRepository;
    private final BatimentRepository batimentRepository;
    private final ReservationSalleRepository reservationRepository;

    // ------------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public List<SalleDTO> findFiltrees(TypeSalle type, StatutSalle statut, Long batimentId) {
        return salleRepository.findAllAvecBatiment().stream()
                .filter(s -> type == null || s.getTypeSalle() == type)
                .filter(s -> statut == null || s.getStatut() == statut)
                .filter(s -> batimentId == null || s.getBatiment().getId().equals(batimentId))
                .sorted(PAR_BATIMENT_PUIS_NOM)
                .map(Mapper::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public SalleDTO findById(Long id) {
        return Mapper.toDTO(trouver(id));
    }

    /** R-O5 : rechercher une salle disponible par criteres (type, capacite, batiment, equipement, date, creneau). */
    @Transactional(readOnly = true)
    public List<SalleDTO> findSallesDisponibles(LocalDate date, LocalTime heureDebut, LocalTime heureFin,
                                                TypeSalle type, Integer capaciteMin, Long batimentId,
                                                String equipement) {
        if (!heureFin.isAfter(heureDebut)) {
            throw new BusinessException("L'heure de fin doit être après l'heure de début");
        }
        String eq = (equipement == null || equipement.isBlank()) ? null : equipement.trim().toLowerCase();
        return salleRepository
                .findSallesDisponibles(date, heureDebut, heureFin, ReservationService.ACTIFS).stream()
                .filter(s -> type == null || s.getTypeSalle() == type)
                .filter(s -> capaciteMin == null || s.getCapacite() >= capaciteMin)
                .filter(s -> batimentId == null || s.getBatiment().getId().equals(batimentId))
                .filter(s -> eq == null || (s.getEquipements() != null && s.getEquipements().toLowerCase().contains(eq)))
                .sorted(PAR_BATIMENT_PUIS_NOM)
                .map(Mapper::toDTO)
                .toList();
    }

    /** R-O6 : planning d'une salle (reservations actives) sur une periode ; 7 jours par defaut. */
    @Transactional(readOnly = true)
    public List<ReservationDTO> planning(Long salleId, LocalDate dateDebut, LocalDate dateFin) {
        trouver(salleId);
        LocalDate debut = dateDebut != null ? dateDebut : LocalDate.now();
        LocalDate fin = dateFin != null ? dateFin : debut.plusDays(6);
        if (fin.isBefore(debut)) {
            throw new BusinessException("La date de fin doit être après la date de début");
        }
        return reservationRepository.findPlanningSalle(salleId, debut, fin, ReservationService.ACTIFS).stream()
                .map(Mapper::toDTO)
                .toList();
    }

    // ----------------------------------------------------------------- ecriture

    public SalleDTO create(SalleDTO dto) {
        Batiment batiment = trouverBatiment(dto.batimentId());
        String nom = dto.nom().trim();
        if (salleRepository.existsByNomIgnoreCaseAndBatimentId(nom, batiment.getId())) {
            throw new BusinessException("La salle '" + nom + "' existe déjà dans le bâtiment '" + batiment.getNom() + "'");
        }
        Salle s = new Salle();
        appliquer(s, dto, nom, batiment);
        return Mapper.toDTO(salleRepository.save(s));
    }

    public SalleDTO update(Long id, SalleDTO dto) {
        Salle s = trouver(id);
        Batiment batiment = trouverBatiment(dto.batimentId());
        String nom = dto.nom().trim();
        if (salleRepository.existsByNomIgnoreCaseAndBatimentIdAndIdNot(nom, batiment.getId(), id)) {
            throw new BusinessException("La salle '" + nom + "' existe déjà dans le bâtiment '" + batiment.getNom() + "'");
        }
        appliquer(s, dto, nom, batiment);
        return Mapper.toDTO(salleRepository.save(s));
    }

    /** R-A7 : une salle avec des reservations actives ne peut pas etre supprimee. */
    public void delete(Long id) {
        Salle s = trouver(id);
        if (reservationRepository.existsBySalleIdAndStatutIn(id, ReservationService.ACTIFS)) {
            throw new BusinessException("Impossible de supprimer la salle '" + s.getNom()
                    + "' : elle a des réservations actives (EN_ATTENTE ou CONFIRMEE)");
        }
        if (reservationRepository.existsBySalleId(id)) {
            throw new BusinessException("Impossible de supprimer la salle '" + s.getNom()
                    + "' : elle a un historique de réservations. Passez-la au statut FERME.");
        }
        salleRepository.delete(s);
    }

    /** R-A2 : changer le statut (DISPONIBLE, EN_MAINTENANCE, FERME). */
    public SalleDTO changerStatut(Long id, StatutSalle statut) {
        Salle s = trouver(id);
        s.setStatut(statut);
        return Mapper.toDTO(salleRepository.save(s));
    }

    // ------------------------------------------------------------------ interne

    private void appliquer(Salle s, SalleDTO dto, String nom, Batiment batiment) {
        s.setNom(nom);
        s.setTypeSalle(dto.typeSalle());
        s.setCapacite(dto.capacite());
        s.setEtage(dto.etage());
        s.setBatiment(batiment);
        s.setEquipements(dto.equipements());
        s.setDescription(dto.description());
        if (dto.statut() != null) {
            s.setStatut(dto.statut());
        }
    }

    private Salle trouver(Long id) {
        return salleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable (id=" + id + ")"));
    }

    private Batiment trouverBatiment(Long id) {
        return batimentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bâtiment introuvable (id=" + id + ")"));
    }
}
