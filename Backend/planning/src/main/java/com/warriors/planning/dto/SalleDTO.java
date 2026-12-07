package com.warriors.planning.dto;

import com.warriors.planning.entities.StatutSalle;
import com.warriors.planning.entities.TypeSalle;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Creation, modification et lecture d'une salle (batimentNom n'est renseigne qu'en lecture). */
public record SalleDTO(
        Long id,

        @NotBlank(message = "Le nom de la salle est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotNull(message = "Le type de salle est obligatoire")
        TypeSalle typeSalle,

        @NotNull(message = "La capacité est obligatoire")
        @Min(value = 1, message = "La capacité doit être au moins 1")
        Integer capacite,

        @NotNull(message = "L'étage est obligatoire")
        @Min(value = 0, message = "L'étage ne peut pas être négatif")
        Integer etage,

        @NotNull(message = "Le bâtiment est obligatoire")
        Long batimentId,

        String batimentNom,

        @Size(max = 500, message = "Les équipements ne doivent pas dépasser 500 caractères")
        String equipements,

        /** Facultatif a la creation : DISPONIBLE par defaut. */
        StatutSalle statut,

        String description
) {
}
