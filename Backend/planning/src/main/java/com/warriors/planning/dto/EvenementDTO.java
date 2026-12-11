package com.warriors.planning.dto;

/**
 * DTO minimal retourné par le microservice Événements.
 * Seuls les champs nécessaires au microservice Planning sont déclarés.
 */
public record EvenementDTO(
        Long id,
        String titre,
        String statut
) {
}
