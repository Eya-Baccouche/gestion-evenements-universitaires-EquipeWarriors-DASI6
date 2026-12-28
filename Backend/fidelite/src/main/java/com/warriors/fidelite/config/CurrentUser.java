package com.warriors.fidelite.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Retrouve l'id Long du participant connecte.
 * Le "sub" de Keycloak est un UUID : l'id Long (celui des autres microservices) doit donc etre
 * ajoute au jeton comme claim (par defaut "user_id", voir README, section Keycloak).
 * Si le claim est absent, on essaie le "sub" au cas ou il serait numerique.
 */
@Component
public class CurrentUser {

    private final String claim;

    public CurrentUser(@Value("${fidelite.security.user-id-claim:user_id}") String claim) {
        this.claim = claim;
    }

    public Long id(Jwt jwt) {
        Object valeur = jwt.getClaim(claim);
        if (valeur == null) {
            valeur = jwt.getSubject();
        }
        if (valeur == null) {
            throw new IllegalArgumentException("Le jeton ne contient ni '" + claim + "' ni 'sub'");
        }
        String texte = String.valueOf(valeur).trim();
        try {
            return Long.valueOf(texte);
        } catch (NumberFormatException e) {
            // Fallback deterministe identique au frontend et a feedback pour les nouveaux inscrits (UUID Keycloak)
            long positive = (texte.hashCode() & 0x7fffffffL);
            return positive == 0L ? 1L : positive;
        }
    }
}
