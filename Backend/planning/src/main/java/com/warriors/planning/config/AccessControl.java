package com.warriors.planning.config;

import com.warriors.planning.entities.RoleDemandeur;
import com.warriors.planning.exceptions.ForbiddenException;

/**
 * Gestion simple des roles. L'API Gateway (jeton Keycloak) ou le frontend (simulation de role)
 * envoie deux en-tetes :
 *   X-User-Id   : identifiant de l'utilisateur (enregistre dans demandePar)
 *   X-User-Role : ADMIN ou ORGANISATEUR (ORGANISATEUR par defaut)
 * En production la Gateway doit ECRASER ces en-tetes a partir du jeton Keycloak.
 */
public final class AccessControl {

    public static final String HEADER_USER = "X-User-Id";
    public static final String HEADER_ROLE = "X-User-Role";

    private AccessControl() {
    }

    public static RoleDemandeur role(String header) {
        if (header == null || header.isBlank()) {
            return RoleDemandeur.ORGANISATEUR;
        }
        try {
            return RoleDemandeur.valueOf(header.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ForbiddenException("Rôle inconnu : " + header + " (ADMIN ou ORGANISATEUR attendu)");
        }
    }

    public static void exigerAdmin(String header) {
        if (role(header) != RoleDemandeur.ADMIN) {
            throw new ForbiddenException("Action réservée à l'administrateur");
        }
    }
}
