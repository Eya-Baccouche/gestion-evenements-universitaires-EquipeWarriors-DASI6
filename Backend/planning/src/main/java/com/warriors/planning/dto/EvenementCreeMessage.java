package com.warriors.planning.dto;

import java.time.LocalDateTime;

/**
 * Message JSON publie par le service Evenements (routing key "evenement.cree", exchange "evenements.topic").
 * Les champs inconnus sont ignores : le service Evenements peut en ajouter sans casser Planning.
 */
public record EvenementCreeMessage(
        Long evenementId,
        String titre,
        Long salleId,
        LocalDateTime dateDebut,
        LocalDateTime dateFin,
        Integer nombrePersonnes
) {
}
