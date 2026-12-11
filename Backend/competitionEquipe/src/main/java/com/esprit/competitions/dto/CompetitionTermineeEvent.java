package com.esprit.competitions.dto;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompetitionTermineeEvent implements Serializable {

    private Long competitionId;
    private String titre;
    private Long evenementId;
    private LocalDateTime dateCloture;

    // Équipe gagnante
    private Long equipeGagnanteId;
    private String nomEquipeGagnante;

    // Champ exact lu par le microservice fidelite (+300 points à chaque membre gagnant)
    private List<Long> participantIds;
}