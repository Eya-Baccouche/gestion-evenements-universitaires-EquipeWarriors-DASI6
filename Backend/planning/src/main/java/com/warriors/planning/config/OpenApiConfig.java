package com.warriors.planning.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger : bouton "Authorize" pour coller un jeton Keycloak (utile quand planning.security.enabled=true). */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Planning des salles", version = "1.0.0",
                description = "Microservice Planning des salles - équipe Warriors"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
