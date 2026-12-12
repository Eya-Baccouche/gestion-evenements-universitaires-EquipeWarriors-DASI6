package com.universite.evenements.dto;

import com.universite.evenements.enums.StatutEvenement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvenementStatutResponse {

    private Long evenementId;
    private StatutEvenement statut;
}
