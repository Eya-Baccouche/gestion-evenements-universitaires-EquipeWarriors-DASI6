package com.warriors.planning.dto;

import com.warriors.planning.entities.StatutSalle;
import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /salles/{id}/statut. */
public record StatutDTO(
        @NotNull(message = "Le statut est obligatoire")
        StatutSalle statut
) {
}
