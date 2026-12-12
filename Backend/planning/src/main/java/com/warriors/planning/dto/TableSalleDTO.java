package com.warriors.planning.dto;

import com.warriors.planning.entities.StatutSalle;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TableSalleDTO(
        Long id,

        @NotBlank(message = "Le numéro de la table est obligatoire")
        @Size(max = 20, message = "Le numéro ne doit pas dépasser 20 caractères")
        String numero,

        @NotNull(message = "La capacité est obligatoire")
        @Min(value = 1, message = "La capacité doit être au moins 1")
        Integer capacite,

        @NotNull(message = "La salle est obligatoire")
        Long salleId,

        String salleNom,

        StatutSalle statut,

        String description
) {
}
