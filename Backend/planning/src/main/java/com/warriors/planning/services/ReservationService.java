package com.warriors.planning.services;

import com.warriors.planning.dto.Mapper;
import com.warriors.planning.dto.ReservationCreateDTO;
import com.warriors.planning.dto.ReservationDTO;
import com.warriors.planning.entities.*;
import com.warriors.planning.exceptions.BusinessException;
import com.warriors.planning.exceptions.ForbiddenException;
import com.warriors.planning.exceptions.ResourceNotFoundException;
import com.warriors.planning.exceptions.ServiceIndisponibleException;
import com.warriors.planning.feign.EvenementClient;
import com.warriors.planning.messaging.ReservationPublisher;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.repositories.SalleRepository;
import com.warriors.planning.repositories.TableSalleRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Regles simples R-S1 a R-S6, admin R-A3 a R-A5, organisateur R-O1 a R-O4.
 * Une reservation est "active" quand son statut est EN_ATTENTE ou CONFIRMEE : elle occupe le creneau.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class ReservationService {

    public static final List<StatutReservation> ACTIFS =
            List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE);

    private static final Long AUCUNE_EXCLUSION = -1L;

    private final ReservationSalleRepository reservationRepository;
    private final SalleRepository salleRepository;
    private final TableSalleRepository tableRepository;
    private final EvenementClient evenementClient;
    private final ReservationPublisher publisher;

    // ------------------------------------------------------------------ lecture

    /** R-A5 : toutes les reservations. */
    @Transactional(readOnly = true)
    public List<ReservationDTO> findAll() {
        return reservationRepository.findAllDetails().stream().map(Mapper::toDTO).toList();
    }

    /** R-A5 : reservations filtrees (statut, salle, demandeur, dates). */
    @Transactional(readOnly = true)
    public List<ReservationDTO> findFiltrees(StatutReservation statut, Long salleId, String demandePar,
                                             LocalDate dateDebut, LocalDate dateFin) {
        String demandeur = (demandePar == null || demandePar.isBlank()) ? null : demandePar.trim().toLowerCase();
        return reservationRepository.findAllDetails().stream()
                .filter(r -> statut == null || r.getStatut() == statut)
                .filter(r -> salleId == null || r.getSalle().getId().equals(salleId))
                .filter(r -> demandeur == null || r.getDemandePar().toLowerCase().contains(demandeur))
                .filter(r -> dateDebut == null || !r.getDateReservation().isBefore(dateDebut))
                .filter(r -> dateFin == null || !r.getDateReservation().isAfter(dateFin))
                .map(Mapper::toDTO)
                .toList();
    }

    /** R-O4 : reservations du demandeur connecte. */
    @Transactional(readOnly = true)
    public List<ReservationDTO> findByDemandeur(String demandePar) {
        return reservationRepository.findByDemandePar(demandePar).stream().map(Mapper::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public ReservationDTO findById(Long id) {
        return Mapper.toDTO(trouver(id));
    }

    // ----------------------------------------------------------------- ecriture

    /** R-O1 : creer une demande (EN_ATTENTE par defaut) apres controle des regles R-S1 a R-S5. */
    public ReservationDTO create(ReservationCreateDTO dto, String demandePar, RoleDemandeur role) {

        // Vérification OpenFeign : si un evenementId est fourni, vérifier qu'il existe
        if (dto.evenementId() != null) {
            try {
                var evenement = evenementClient.getEvenement(dto.evenementId());
                if (evenement == null) {
                    log.warn("[Feign] Microservice Événements indisponible → réservation créée sans vérification (evenementId={})",
                            dto.evenementId());
                } else {
                    log.info("[Feign] Événement {} trouvé : '{}' (statut={})",
                            evenement.id(), evenement.titre(), evenement.statut());
                }
            } catch (Exception e) {
                throw new BusinessException("L'événement #" + dto.evenementId()
                        + " est introuvable dans le microservice Événements");
            }
        }

        return creerReservation(dto, demandePar, role);
    }

    /**
     * Création interne depuis RabbitMQ (VerrouEvenementService, ModificationEvenementService).
     * Pas de vérification Feign — l'événement vient directement du microservice Événements.
     */
    public ReservationDTO createInterne(ReservationCreateDTO dto, String demandePar, RoleDemandeur role) {
        return creerReservation(dto, demandePar, role);
    }

    private ReservationDTO creerReservation(ReservationCreateDTO dto, String demandePar, RoleDemandeur role) {
        ReservationSalle r = new ReservationSalle();
        r.setStatut(StatutReservation.EN_ATTENTE);
        r.setDemandePar(demandePar);
        r.setRoleDemandeur(role);
        appliquer(r, dto, AUCUNE_EXCLUSION);
        return Mapper.toDTO(reservationRepository.saveAndFlush(r));
    }

    /** R-O2 : modifier sa propre demande, seulement si elle est EN_ATTENTE. */
    public ReservationDTO update(Long id, ReservationCreateDTO dto, String utilisateur) {
        ReservationSalle r = trouver(id);
        if (!r.getDemandePar().equals(utilisateur)) {
            throw new ForbiddenException("Vous ne pouvez modifier que vos propres demandes");
        }
        if (r.getStatut() != StatutReservation.EN_ATTENTE) {
            throw new BusinessException("Seule une demande EN_ATTENTE peut être modifiée (statut actuel : "
                    + r.getStatut() + ")");
        }
        appliquer(r, dto, r.getId());
        return Mapper.toDTO(reservationRepository.saveAndFlush(r));
    }

    /** R-O3 / R-A4 : annuler (EN_ATTENTE ou CONFIRMEE -> ANNULEE). Le proprietaire ou un ADMIN. */
    public ReservationDTO annuler(Long id, String utilisateur, RoleDemandeur role) {
        ReservationSalle r = trouver(id);
        if (role != RoleDemandeur.ADMIN && !r.getDemandePar().equals(utilisateur)) {
            throw new ForbiddenException("Vous ne pouvez annuler que vos propres réservations");
        }
        if (!ACTIFS.contains(r.getStatut())) {
            throw new BusinessException("Seule une réservation EN_ATTENTE ou CONFIRMEE peut être annulée (statut actuel : "
                    + r.getStatut() + ")");
        }
        r.setStatut(StatutReservation.ANNULEE);
        return Mapper.toDTO(reservationRepository.save(r));
    }

    /** R-A3 : valider (EN_ATTENTE -> CONFIRMEE), le chevauchement est verifie a nouveau. */
    public ReservationDTO valider(Long id) {
        ReservationSalle r = trouver(id);
        if (r.getStatut() != StatutReservation.EN_ATTENTE) {
            throw new BusinessException("Seule une demande EN_ATTENTE peut être validée (statut actuel : "
                    + r.getStatut() + ")");
        }
        if (compterConflits(r.getSalle(), r.getTableSalle(), r.getDateReservation(),
                r.getHeureDebut(), r.getHeureFin(), r.getId()) > 0) {
            throw new BusinessException("Validation impossible : un autre créneau occupe désormais cette salle (R-S1)");
        }
        r.setStatut(StatutReservation.CONFIRMEE);
        r.setMotifRefus(null);
        ReservationSalle sauvegardee = reservationRepository.save(r);
        // Notifier le microservice Événements si la réservation est liée à un événement
        publisher.publierConfirmation(sauvegardee);
        return Mapper.toDTO(sauvegardee);
    }

    /** R-A3 : refuser (EN_ATTENTE -> REFUSEE), le motif est obligatoire. */
    public ReservationDTO refuser(Long id, String motifRefus) {
        ReservationSalle r = trouver(id);
        if (r.getStatut() != StatutReservation.EN_ATTENTE) {
            throw new BusinessException("Seule une demande EN_ATTENTE peut être refusée (statut actuel : "
                    + r.getStatut() + ")");
        }
        if (motifRefus == null || motifRefus.isBlank()) {
            throw new BusinessException("Le motif de refus est obligatoire");
        }
        r.setStatut(StatutReservation.REFUSEE);
        r.setMotifRefus(motifRefus.trim());
        ReservationSalle sauvegardee = reservationRepository.save(r);
        // Notifier le microservice Événements si la réservation est liée à un événement
        publisher.publierRefus(sauvegardee, motifRefus.trim());
        return Mapper.toDTO(sauvegardee);
    }

    // ------------------------------------------------------------------ interne

    /** Controle R-S2, R-S5, R-S4, R-S1 puis copie les champs sur l'entite. */
    private void appliquer(ReservationSalle r, ReservationCreateDTO dto, Long excludeId) {
        // R-S2 : heure de fin apres heure de debut
        if (!dto.heureFin().isAfter(dto.heureDebut())) {
            throw new BusinessException("L'heure de fin doit être après l'heure de début (R-S2)");
        }

        Salle salle = salleRepository.findById(dto.salleId())
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable (id=" + dto.salleId() + ")"));

        // R-S5 : la salle doit etre DISPONIBLE
        if (salle.getStatut() != StatutSalle.DISPONIBLE) {
            throw new BusinessException("La salle '" + salle.getNom() + "' n'est pas réservable (statut : "
                    + salle.getStatut() + ") (R-S5)");
        }

        TableSalle table = null;
        if (dto.tableId() != null) {
            table = tableRepository.findById(dto.tableId())
                    .orElseThrow(() -> new ResourceNotFoundException("Table introuvable (id=" + dto.tableId() + ")"));
            if (!table.getSalle().getId().equals(salle.getId())) {
                throw new BusinessException("La table '" + table.getNumero() + "' n'appartient pas à la salle '"
                        + salle.getNom() + "'");
            }
            if (table.getStatut() != StatutSalle.DISPONIBLE) {
                throw new BusinessException("La table '" + table.getNumero() + "' n'est pas réservable (statut : "
                        + table.getStatut() + ")");
            }
        }

        // R-S4 : nombre de personnes <= capacite (de la table si une table est reservee)
        int capacite = table != null ? table.getCapacite() : salle.getCapacite();
        if (dto.nombrePersonnes() > capacite) {
            throw new BusinessException("Capacité insuffisante : " + dto.nombrePersonnes() + " personnes pour "
                    + capacite + " places (R-S4)");
        }

        // R-S1 : pas de chevauchement
        if (compterConflits(salle, table, dto.dateReservation(), dto.heureDebut(), dto.heureFin(), excludeId) > 0) {
            throw new BusinessException("Créneau déjà occupé : la salle '" + salle.getNom()
                    + "' est déjà réservée sur cette plage horaire (R-S1)");
        }

        r.setSalle(salle);
        r.setTableSalle(table);
        r.setTitre(dto.titre().trim());
        r.setDescription(dto.description());
        r.setDateReservation(dto.dateReservation());
        r.setHeureDebut(dto.heureDebut());
        r.setHeureFin(dto.heureFin());
        r.setNombrePersonnes(dto.nombrePersonnes());
        r.setEvenementId(dto.evenementId());
    }

    /**
     * Reservation de la salle entiere : conflit avec toute reservation active de la salle.
     * Reservation d'une table : conflit avec la meme table ou avec une reservation de la salle entiere.
     */
    private long compterConflits(Salle salle, TableSalle table, LocalDate date,
                                 java.time.LocalTime debut, java.time.LocalTime fin, Long excludeId) {
        return table == null
                ? reservationRepository.compterConflitsSalle(salle.getId(), date, debut, fin, ACTIFS, excludeId)
                : reservationRepository.compterConflitsTable(salle.getId(), table.getId(), date, debut, fin,
                ACTIFS, excludeId);
    }

    private ReservationSalle trouver(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation introuvable (id=" + id + ")"));
    }
}
