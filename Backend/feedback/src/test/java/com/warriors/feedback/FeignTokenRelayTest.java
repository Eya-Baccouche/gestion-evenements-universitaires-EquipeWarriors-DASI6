package com.warriors.feedback;

import com.warriors.feedback.config.FeignTokenRelay;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class FeignTokenRelayTest {

    private final RequestInterceptor interceptor = new FeignTokenRelay().bearerTokenRelay();

    @AfterEach
    void clean() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void avecJeton_ajouteAuthorization() {
        Jwt jwt = Jwt.withTokenValue("abc.def.ghi").header("alg", "none").subject("u")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        RequestTemplate t = new RequestTemplate();
        interceptor.apply(t);
        assertEquals(List.of("Bearer abc.def.ghi"), List.copyOf((Collection<String>) t.headers().get("Authorization")));
    }

    @Test
    void sansJeton_aucunEnTete() {
        RequestTemplate t = new RequestTemplate();
        interceptor.apply(t);
        assertFalse(t.headers().containsKey("Authorization"));
    }
}
