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
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private Long salleId;
    private Long organisateurId;
    private Integer capacite;
    private String statut;
    private Boolean materielRestitue;
    private long nombreInscrits;
}