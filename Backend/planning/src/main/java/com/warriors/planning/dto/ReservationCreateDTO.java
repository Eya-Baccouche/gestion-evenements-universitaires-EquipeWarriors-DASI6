package com.warriors.planning.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** Creation et modification d'une reservation. Le demandeur et son role viennent de l'authentification. */
public record ReservationCreateDTO(

        @NotNull(message = "La salle est obligatoire")
        Long salleId,

        /** Facultatif : ne reserver qu'une table de la salle. */
        Long tableId,

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 200, message = "Le titre ne doit pas dépasser 200 caractères")
        String titre,

        String description,

        @NotNull(message = "La date de réservation est obligatoire")
        @FutureOrPresent(message = "La date de réservation ne peut pas être dans le passé")
        LocalDate dateReservation,

        @NotNull(message = "L'heure de début est obligatoire")
        LocalTime heureDebut,

        @NotNull(message = "L'heure de fin est obligatoire")
        LocalTime heureFin,

        @NotNull(message = "Le nombre de personnes est obligatoire")
        @Min(value = 1, message = "Le nombre de personnes doit être au moins 1")
        Integer nombrePersonnes,

        /** Facultatif : evenement du service Evenements. */
        Long evenementId
) {
}
