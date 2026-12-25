package com.warriors.planning.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Message publié par Planning vers l'exchange "evenements.topic".
 *
 * routing key "planning.salle.confirmee" → réservation validée
 * routing key "planning.salle.refusee"   → réservation refusée
 *
 * Consommé par le microservice Événements pour mettre à jour
 * le statut de l'événement (BROUILLON → CONFIRME ou ANNULE).
 */
public record SalleConfirmeeMessage(
        Long evenementId,
        Long reservationId,
        Long salleId,
        String salleNom,
        String batimentNom,
        LocalDate dateReservation,
        LocalTime heureDebut,
        LocalTime heureFin,
        String statut,   // "CONFIRMEE" ou "REFUSEE"
        String motif     // renseigné uniquement en cas de refus
) {
}
