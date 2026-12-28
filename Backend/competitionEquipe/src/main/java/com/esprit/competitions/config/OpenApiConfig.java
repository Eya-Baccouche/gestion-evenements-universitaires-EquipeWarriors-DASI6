package com.esprit.competitions.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Value("${KEYCLOAK_ISSUER_URI:http://localhost:9090/realms/events}")
    private String keycloakIssuerUri;

    @Bean
    public OpenAPI competitionOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Compétitions & Équipes")
                        .description("Microservice Compétitions, Hackathons, Équipes, Smart Matching, Projets, Jurys et Annonces — Équipe Warriors")
                        .version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes("keycloakOAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .description("Connexion directe Keycloak (coller uniquement votre Client Secret — sans Postman)")
                                .flows(new OAuthFlows()
                                        .clientCredentials(new OAuthFlow()
                                                .tokenUrl(keycloakIssuerUri + "/protocol/openid-connect/token")
                                                .scopes(new Scopes()))))
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Optionnel : coller un Access Token JWT (eyJhbGci...)")))
                .addSecurityItem(new SecurityRequirement().addList("keycloakOAuth"))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
