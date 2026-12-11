package com.universite.evenements.event;

import com.universite.evenements.enums.TypeEvenement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvenementCreeEvent {

    private Long evenementId;
    private String titre;
    private TypeEvenement type;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private Long salleId;
    private Long organisateurId;
    private Integer capacite;
    private Integer nombrePersonnes;
    private Integer nbTables;
    private Integer nbStands;
    private List<String> materielsDemandes;
}

