package com.warriors.planning.messaging;

import com.warriors.planning.config.RabbitMQConfig;
import com.warriors.planning.dto.EvenementCreeMessage;
import com.warriors.planning.dto.ReservationCreateDTO;
import com.warriors.planning.entities.RoleDemandeur;
import com.warriors.planning.entities.StatutReservation;
import com.warriors.planning.repositories.ReservationSalleRepository;
import com.warriors.planning.services.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Consommateur RabbitMQ.
 * Reçoit "evenement.cree" depuis le microservice Événements.
 * Crée automatiquement une réservation EN_ATTENTE pour la salle demandée.
 * Idempotent : si une réservation active existe déjà pour cet événement → ignoré.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EvenementCreeConsumer {

    private final ReservationService reservationService;
    private final ReservationSalleRepository reservationRepository;

    @RabbitListener(queues = RabbitMQConfig.EVENEMENT_CREE_QUEUE)
    public void onEvenementCree(EvenementCreeMessage msg) {
        log.info("[RabbitMQ ←] evenement.cree reçu → evenementId={} salleId={} date={}",
                msg.evenementId(), msg.salleId(), msg.dateDebut());

        // 1. Vérification des champs obligatoires
        if (msg.salleId() == null || msg.dateDebut() == null || msg.dateFin() == null) {
            log.warn("[RabbitMQ ←] Message incomplet pour evenementId={} → ignoré", msg.evenementId());
            return;
        }

        // 2. Idempotence : on ne crée pas deux fois une réservation pour le même événement
        if (reservationRepository.existsByEvenementIdAndStatutIn(
                msg.evenementId(),
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE))) {
            log.warn("[RabbitMQ ←] Réservation déjà active pour evenementId={} → ignoré", msg.evenementId());
            return;
        }

        // 3. Création de la réservation EN_ATTENTE
        try {
            ReservationCreateDTO dto = new ReservationCreateDTO(
                    msg.salleId(),
                    null,
                    msg.titre() != null ? msg.titre() : "Événement #" + msg.evenementId(),
                    "Réservation automatique via microservice Événements",
                    msg.dateDebut().toLocalDate(),
                    msg.dateDebut().toLocalTime(),
                    msg.dateFin().toLocalTime(),
                    msg.nombrePersonnes() != null ? msg.nombrePersonnes() : 1,
                    msg.evenementId()
            );

            reservationService.create(dto, "evenements-service", RoleDemandeur.ORGANISATEUR);
            log.info("[RabbitMQ ←] Réservation EN_ATTENTE créée pour evenementId={}", msg.evenementId());

        } catch (Exception e) {
            log.error("[RabbitMQ ←] Échec création réservation pour evenementId={} : {}",
                    msg.evenementId(), e.getMessage());
        }
    }
}
