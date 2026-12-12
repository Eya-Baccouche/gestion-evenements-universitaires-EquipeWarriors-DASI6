package com.esprit.competitions.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InscriptionDTO {
    private Long id;
    private Long participantId;
    private String statut;
    private LocalDateTime date;
    private String qrCode;
    private Boolean present;
    private LocalDateTime dateCheckIn;
    private Long evenementId;
    private String evenementTitre;
    private LocalDateTime evenementDateDebut;
    private LocalDateTime evenementDateFin;
}
