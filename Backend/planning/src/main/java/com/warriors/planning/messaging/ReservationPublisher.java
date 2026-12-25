package com.warriors.planning.messaging;

import com.warriors.planning.config.RabbitMQConfig;
import com.warriors.planning.dto.SalleConfirmeeMessage;
import com.warriors.planning.entities.ReservationSalle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie les événements de réservation vers le microservice Événements.
 * Appelé uniquement quand la réservation est liée à un événement (evenementId != null).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationPublisher {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Publie "planning.salle.confirmee" après la validation d'une réservation.
     * Le service Événements met l'événement en CONFIRME.
     */
    public void publierConfirmation(ReservationSalle r) {
        if (r.getEvenementId() == null) return;

        SalleConfirmeeMessage msg = new SalleConfirmeeMessage(
                r.getEvenementId(),
                r.getId(),
                r.getSalle().getId(),
                r.getSalle().getNom(),
                r.getSalle().getBatiment().getNom(),
                r.getDateReservation(),
                r.getHeureDebut(),
                r.getHeureFin(),
                "CONFIRMEE",
                null
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.SALLE_CONFIRMEE_KEY,
                msg
        );
        log.info("[RabbitMQ →] planning.salle.confirmee publié → evenementId={} salle={}",
                r.getEvenementId(), r.getSalle().getNom());
    }

    /**
     * Publie "planning.salle.refusee" après le refus d'une réservation.
     * Le service Événements peut annuler l'événement ou notifier l'organisateur.
     */
    public void publierRefus(ReservationSalle r, String motif) {
        if (r.getEvenementId() == null) return;

        SalleConfirmeeMessage msg = new SalleConfirmeeMessage(
                r.getEvenementId(),
                r.getId(),
                r.getSalle().getId(),
                r.getSalle().getNom(),
                r.getSalle().getBatiment().getNom(),
                r.getDateReservation(),
                r.getHeureDebut(),
                r.getHeureFin(),
                "REFUSEE",
                motif
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.SALLE_REFUSEE_KEY,
                msg
        );
        log.info("[RabbitMQ →] planning.salle.refusee publié → evenementId={} motif={}",
                r.getEvenementId(), motif);
    }
}
