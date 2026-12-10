package com.universite.evenements.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlanningDisponibiliteResponse {

    private Long salleId;
    private String salleNom;
    private boolean disponible;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String message;
}

