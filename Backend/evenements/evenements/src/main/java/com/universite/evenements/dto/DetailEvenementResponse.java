package com.universite.evenements.dto;

import com.universite.evenements.enums.NiveauPublic;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetailEvenementResponse {

    private Long id;

    private String langue;

    private NiveauPublic niveau;

    private Integer nbTables;

    private Integer nbStands;

    private List<String> materielsDemandes;

    private List<String> hashtags;
}
