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
public class InscriptionValideeEvent {

    private Long inscriptionId;
    private Long evenementId;
    private Long participantId;
    private LocalDateTime date;
}

