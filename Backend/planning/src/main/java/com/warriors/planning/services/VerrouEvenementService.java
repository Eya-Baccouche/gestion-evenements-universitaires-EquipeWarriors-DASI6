package com.warriors.planning.services;

import com.warriors.planning.dto.EvenementCreeMessage;
import com.warriors.planning.dto.ReservationCreateDTO;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.entities.RoleDemandeur;
import com.warriors.planning.repositories.ReservationSalleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * evenement.cree : pose un verrou immediat sur la salle retenue (reservation CONFIRMEE) pour que
 * les creneaux concurrents soient refuses par R-S1. Traitement idempotent : un message rejoue
 * ne cree pas de doublon.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerrouEvenementService {

    public static final String DEMANDEUR = "evenements-service";

    private final ReservationService reservationService;
    private final ReservationSalleRepository reservationRepository;

    @Transactional
    public void verrouiller(EvenementCreeMessage m) {
        if (m.evenementId() == null || m.salleId() == null || m.dateDebut() == null || m.dateFin() == null) {
            log.warn("Message evenement.cree incomplet, ignoré : {}", m);
            return;
        }
        if (!m.dateFin().isAfter(m.dateDebut())) {
            log.warn("Message evenement.cree ignoré (fin avant début) : {}", m);
            return;
        }
        if (reservationRepository.existsByEvenementIdAndStatutIn(m.evenementId(), ReservationService.ACTIFS)) {
            log.info("Événement {} déjà verrouillé, message ignoré", m.evenementId());
            return;
        }

        String titre = (m.titre() == null || m.titre().isBlank()) ? "Événement #" + m.evenementId() : m.titre();
        int personnes = (m.nombrePersonnes() == null || m.nombrePersonnes() < 1) ? 1 : m.nombrePersonnes();

        // Une reservation par jour : un evenement sur plusieurs jours est decoupe jour par jour.
        LocalDate premier = m.dateDebut().toLocalDate();
        LocalDate dernier = m.dateFin().toLocalDate();
        for (LocalDate jour = premier; !jour.isAfter(dernier); jour = jour.plusDays(1)) {
            LocalTime debut = jour.equals(premier) ? m.dateDebut().toLocalTime() : LocalTime.MIN;
            LocalTime fin = jour.equals(dernier) ? m.dateFin().toLocalTime() : LocalTime.of(23, 59);
            if (!fin.isAfter(debut)) {
                continue;
            }
            ReservationCreateDTO dto = new ReservationCreateDTO(m.salleId(), null, titre,
                    "Verrou automatique (événement " + m.evenementId() + ")", jour, debut, fin,
                    personnes, m.evenementId());
            ReservationDTO creee = reservationService.createInterne(dto, DEMANDEUR, RoleDemandeur.ADMIN);
            reservationService.valider(creee.id());
            log.info("Salle {} verrouillée le {} de {} à {} pour l'événement {}", m.salleId(), jour, debut, fin,
                    m.evenementId());
        }
    }
}
