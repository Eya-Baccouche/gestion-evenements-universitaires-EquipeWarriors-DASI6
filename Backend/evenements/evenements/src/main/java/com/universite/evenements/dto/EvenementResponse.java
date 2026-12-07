package com.universite.evenements.dto;

import com.universite.evenements.enums.StatutEvenement;
import com.universite.evenements.enums.TypeEvenement;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class EvenementResponse {

    private Long id;
    private String titre;
    private String description;
    private TypeEvenement type;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private Long salleId;
    private Long organisateurId;
    private Integer capacite;
    private StatutEvenement statut;
    private Boolean materielRestitue;
    private long nombreInscrits;
    private DetailEvenementResponse detail;
}
