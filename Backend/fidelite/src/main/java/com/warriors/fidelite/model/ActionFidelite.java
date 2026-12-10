package com.warriors.fidelite.model;

public enum ActionFidelite {
    /** Participation a une conference ou a un evenement (+50). */
    PARTICIPATION,
    /** Avis depose apres l'evenement (+20). */
    AVIS,
    /** Victoire a un hackathon / challenge (+300). */
    VICTOIRE_HACKATHON,
    /** Points depenses pour une recompense. */
    ECHANGE,
    /** Ajustement manuel (positif ou negatif) fait par un administrateur. */
    AJUSTEMENT_ADMIN
}
