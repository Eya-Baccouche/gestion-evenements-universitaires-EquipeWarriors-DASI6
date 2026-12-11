package com.esprit.competitions.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HackathonCreeEvent {
    private Long evenementId;
    private String titre;
    private String description;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private Integer capacite;
    private Integer nbTables;
    private Long organisateurId;
}
