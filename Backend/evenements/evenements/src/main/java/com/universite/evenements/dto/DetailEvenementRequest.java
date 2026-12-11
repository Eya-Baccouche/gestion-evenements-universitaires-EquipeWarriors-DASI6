package com.universite.evenements.dto;

import com.universite.evenements.enums.NiveauPublic;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class DetailEvenementRequest {

    private String langue;

    private NiveauPublic niveau;

    private Integer nbTables;

    private Integer nbStands;

    private List<String> materielsDemandes = new ArrayList<>();

    private List<String> hashtags = new ArrayList<>();
}
