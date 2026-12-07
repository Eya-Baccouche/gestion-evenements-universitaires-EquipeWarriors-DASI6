package com.warriors.planning.dto;

public record OccupationSalleDTO(
        Long salleId,
        String salleNom,
        String batimentNom,
        double heuresReservees,
        double tauxOccupation
) {
}
