package com.warriors.planning.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BatimentDTO(
        Long id,

        @NotBlank(message = "Le nom du bâtiment est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "L'adresse est obligatoire")
        @Size(max = 255, message = "L'adresse ne doit pas dépasser 255 caractères")
        String adresse,

        @NotNull(message = "Le nombre d'étages est obligatoire")
        @Min(value = 1, message = "Le nombre d'étages doit être au moins 1")
        Integer nbEtages
) {
}
