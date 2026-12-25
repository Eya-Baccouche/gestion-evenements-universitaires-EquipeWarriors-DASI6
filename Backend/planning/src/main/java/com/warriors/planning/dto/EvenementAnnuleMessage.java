package com.warriors.planning.dto;

/**
 * Message JSON publié par le microservice Événements sur l'exchange "evenements.topic"
 * avec la routing key "evenement.annule".
 * Planning reçoit ce message et annule automatiquement la réservation liée.
 */
public record EvenementAnnuleMessage(
        Long evenementId,
        String motif
) {
}
