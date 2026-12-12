package com.warriors.planning.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reponse de GET /api/salles/{id}/disponibilite (appel OpenFeign du service Evenements).
 * disponible = true : la salle est libre sur tout l'intervalle ; sinon "message" explique pourquoi
 * et "conflits" liste les reservations actives qui chevauchent l'intervalle.
 */
public record DisponibiliteDTO(
        Long salleId,
        String salleNom,
        boolean disponible,
        LocalDateTime debut,
        LocalDateTime fin,
        String message,
        List<ReservationDTO> conflits
) {
}
