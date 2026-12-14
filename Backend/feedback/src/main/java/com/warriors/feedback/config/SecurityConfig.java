package com.warriors.feedback.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

/** Securite Keycloak (JWT). Desactivee avec le profil "dev". Roles : ADMIN, ORGANISATEUR, PARTICIPANT. */
@Configuration
@Profile("!dev")
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/actuator/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/events/*/feedback").hasAnyRole("PARTICIPANT", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/events/*/feedback/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/events/*/feedback/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/speakers", "/assignments").hasAnyRole("ADMIN", "ORGANISATEUR")
                        .requestMatchers(HttpMethod.PUT, "/speakers/*").hasAnyRole("ADMIN", "ORGANISATEUR")
                        .requestMatchers(HttpMethod.DELETE, "/speakers/*", "/assignments/*").hasAnyRole("ADMIN", "ORGANISATEUR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakConverter())));
        return http.build();
    }

    /** Transforme realm_access.roles de Keycloak en ROLE_ADMIN, ROLE_PARTICIPANT... */
    private Converter<Jwt, AbstractAuthenticationToken> keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
                return roles.stream()
                        .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase()))
                        .toList();
            }
            return Collections.<GrantedAuthority>emptyList();
        });
        return converter;
    }
}
