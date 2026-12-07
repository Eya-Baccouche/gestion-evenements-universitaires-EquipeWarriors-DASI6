package com.warriors.planning.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de PATCH /reservations/{id}/refuser. */
public record RefusDTO(
        @NotBlank(message = "Le motif de refus est obligatoire")
        @Size(max = 1000, message = "Le motif ne doit pas dépasser 1000 caractères")
        String motifRefus
) {
}
