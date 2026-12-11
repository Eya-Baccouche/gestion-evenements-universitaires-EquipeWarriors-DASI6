package com.warriors.planning.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Securite Keycloak (OAuth2 Resource Server) du microservice Planning.
 *
 * planning.security.enabled=false (defaut) : tout est ouvert, le role vient des en-tetes X-User-*.
 * planning.security.enabled=true           : un jeton JWT Keycloak valide est obligatoire (401 sinon) ;
 *                                            l'utilisateur et le role viennent du jeton.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "planning.security.enabled", havingValue = "true")
    public SecurityFilterChain jwtFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Actuator et Swagger restent accessibles sans jeton
                        .requestMatchers("/actuator/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                        .permitAll()
                        // Appel OpenFeign du service Evenements (inter-services, hors Gateway)
                        .requestMatchers("/api/salles/*/disponibilite").permitAll()
                        // Tout le reste exige un jeton valide
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())))
                .addFilterAfter(new KeycloakHeadersFilter(), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "planning.security.enabled", havingValue = "false", matchIfMissing = true)
    public SecurityFilterChain ouvertFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    private JwtAuthenticationConverter jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extraireRoles);
        return converter;
    }

    /** Roles Keycloak : realm_access.roles + resource_access.<client>.roles, transformes en ROLE_ADMIN, ROLE_USER... */
    private Collection<GrantedAuthority> extraireRoles(Jwt jwt) {
        Set<String> roles = new LinkedHashSet<>();
        Object realm = jwt.getClaim("realm_access");
        ajouterRoles(roles, realm);
        Object ressources = jwt.getClaim("resource_access");
        if (ressources instanceof Map<?, ?> clients) {
            for (Object client : clients.values()) {
                ajouterRoles(roles, client);
            }
        }
        return roles.stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.toUpperCase()))
                .toList();
    }

    private void ajouterRoles(Set<String> roles, Object acces) {
        if (acces instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> liste) {
            for (Object r : liste) {
                roles.add(String.valueOf(r));
            }
        }
    }
}
