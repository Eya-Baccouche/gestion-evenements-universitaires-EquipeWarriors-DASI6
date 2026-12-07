package com.esprit.competitions.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvenementDTO {
    private Long id;
    private String titre;
    private String description;
    private String type;
    private LocalDateTime date;
    private Long salleId;
    private Integer capacite;
    private String statut;
    private long nombreInscrits;
}