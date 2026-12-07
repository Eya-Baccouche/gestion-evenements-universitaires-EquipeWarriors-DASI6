package com.universite.evenements.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterielRestitueEvent {

    private Long evenementId;
    private String etat;
    private LocalDateTime dateRestitution;
}

