package com.warriors.planning.consumer;

import com.warriors.planning.config.RabbitMQConfig;
import com.warriors.planning.dto.EvenementAnnuleMessage;
import com.warriors.planning.entities.ReservationSalle;
import com.warriors.planning.entities.StatutReservation;
import com.warriors.planning.repositories.ReservationSalleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consommateur RabbitMQ — reçoit "evenement.annule" depuis le microservice Événements.
 * Annule automatiquement toutes les réservations actives liées à cet événement.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvenementAnnuleConsumer {

    private final ReservationSalleRepository reservationRepository;

    @RabbitListener(queues = RabbitMQConfig.EVENEMENT_ANNULE_QUEUE)
    @Transactional
    public void recevoirEvenementAnnule(EvenementAnnuleMessage message) {
        log.info("[RabbitMQ ←] evenement.annule reçu → evenementId={}", message.evenementId());

        if (message.evenementId() == null) {
            log.warn("[RabbitMQ ←] Message evenement.annule incomplet → ignoré");
            return;
        }

        // Trouver toutes les réservations actives liées à cet événement
        List<ReservationSalle> reservations = reservationRepository
                .findAllDetails()
                .stream()
                .filter(r -> message.evenementId().equals(r.getEvenementId()))
                .filter(r -> List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE)
                        .contains(r.getStatut()))
                .toList();

        if (reservations.isEmpty()) {
            log.info("[RabbitMQ ←] Aucune réservation active pour evenementId={} → rien à annuler",
                    message.evenementId());
            return;
        }

        // Annuler chaque réservation
        for (ReservationSalle r : reservations) {
            r.setStatut(StatutReservation.ANNULEE);
            r.setMotifRefus(message.motif() != null
                    ? "Événement annulé : " + message.motif()
                    : "Événement annulé automatiquement");
            reservationRepository.save(r);
            log.info("[RabbitMQ ←] Réservation {} annulée automatiquement pour evenementId={}",
                    r.getId(), message.evenementId());
        }
    }
}
