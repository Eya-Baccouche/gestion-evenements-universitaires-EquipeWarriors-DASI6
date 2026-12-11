package com.warriors.planning.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record StatistiqueDTO(
        LocalDate dateDebut,
        LocalDate dateFin,
        long totalReservations,
        Map<String, Long> reservationsParStatut,
        List<OccupationSalleDTO> occupationParSalle,
        List<OccupationSalleDTO> top5Salles
) {
}
