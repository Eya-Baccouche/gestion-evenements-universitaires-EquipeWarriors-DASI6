package com.warriors.planning.dto;

import com.warriors.planning.entities.RoleDemandeur;
import com.warriors.planning.entities.StatutReservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReservationDTO(
        Long id,
        Long salleId,
        String salleNom,
        String batimentNom,
        Long tableId,
        String tableNumero,
        String titre,
        String description,
        LocalDate dateReservation,
        LocalTime heureDebut,
        LocalTime heureFin,
        StatutReservation statut,
        String demandePar,
        RoleDemandeur roleDemandeur,
        Long evenementId,
        Integer nombrePersonnes,
        String motifRefus,
        LocalDateTime dateCreation,
        LocalDateTime dateModification
) {
}
