package com.warriors.fidelite.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Historique des gains et des depenses de points.
 *
 * Anti-doublon : pour PARTICIPATION, AVIS et VICTOIRE_HACKATHON, le champ {@code cle}
 * (participantId_evenementId_ACTION) est unique : MongoDB refuse un 2e gain identique.
 * Pour ECHANGE et AJUSTEMENT_ADMIN, {@code cle} est vide (index "sparse").
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "mouvements")
public class Mouvement {

    /** Identifiant Long genere par SequenceService. */
    @Id
    private Long id;

    @Indexed
    private Long participantId;

    /** Evenement a l'origine des points. Vide pour un ECHANGE ou un ajustement. */
    private Long evenementId;

    private ActionFidelite action;

    /** Positif pour un gain, negatif pour une depense. */
    private int points;

    private LocalDateTime date;

    /** Raison de l'ajustement (AJUSTEMENT_ADMIN uniquement). */
    private String motif;

    /** Administrateur (sub Keycloak) qui a fait l'ajustement (AJUSTEMENT_ADMIN uniquement). */
    private String adminSub;

    /** Cle anti-doublon, unique : participantId_evenementId_ACTION. */
    @Indexed(unique = true, sparse = true)
    private String cle;
}
