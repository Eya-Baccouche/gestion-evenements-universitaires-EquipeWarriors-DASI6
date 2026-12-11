package com.warriors.planning.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Mode Keycloak : X-User-Id et X-User-Role sont ECRASES a partir du jeton JWT valide.
 * Un client ne peut donc pas se faire passer pour un admin en envoyant lui-meme ces en-tetes.
 * Le jeton donne : utilisateur = preferred_username, role = ADMIN si le role Keycloak "admin"
 * est present, sinon ORGANISATEUR (role Keycloak "user").
 */
public class KeycloakHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
            String utilisateur = jwtAuth.getToken().getClaimAsString("preferred_username");
            if (utilisateur == null || utilisateur.isBlank()) {
                utilisateur = jwtAuth.getName();
            }
            Map<String, String> entetes = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            entetes.put(AccessControl.HEADER_USER, utilisateur);
            entetes.put(AccessControl.HEADER_ROLE, admin ? "ADMIN" : "ORGANISATEUR");
            chain.doFilter(new EntetesRequest(request, entetes), response);
        } else {
            chain.doFilter(request, response);
        }
    }

    /** Requete dont certains en-tetes sont remplaces. */
    private static class EntetesRequest extends HttpServletRequestWrapper {

        private final Map<String, String> remplaces;

        EntetesRequest(HttpServletRequest request, Map<String, String> remplaces) {
            super(request);
            this.remplaces = remplaces;
        }

        @Override
        public String getHeader(String name) {
            String valeur = remplaces.get(name);
            return valeur != null ? valeur : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            String valeur = remplaces.get(name);
            return valeur != null ? Collections.enumeration(List.of(valeur)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> noms = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
            noms.addAll(remplaces.keySet());
            return Collections.enumeration(noms);
        }
    }
}
