package com.esprit.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import reactor.core.publisher.Mono;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    @Value("${KEYCLOAK_INTERNAL_URL:http://localhost:9090}")
    private String keycloakInternalUrl;

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    public GlobalFilter stripOriginForDownstreamFilter() {
        return (exchange, chain) -> {
            var request = exchange.getRequest().mutate()
                    .headers(h -> h.remove(HttpHeaders.ORIGIN))
                    .build();
            return chain.filter(exchange.mutate().request(request).build());
        };
    }

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder, ObjectMapper objectMapper) {
        return builder.routes()
                // ==================== Proxy Keycloak OIDC (local, Radmin VPN, KillerCoda sans CORS) ====================
                .route("keycloak-oidc", r -> r
                        .path("/realms/**")
                        .uri(keycloakInternalUrl))

                // ==================== Documentation OpenAPI agrégée ====================
                .route("openapi-competitionEquipe", r -> r
                        .path("/v3/api-docs/competitionEquipe")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/Competitions&Equipes/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/Competitions&Equipes", objectMapper))))
                        .uri("lb://competitionEquipe"))

                .route("openapi-evenements", r -> r
                        .path("/v3/api-docs/evenements-service")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://evenements-service"))

                .route("openapi-planning", r -> r
                        .path("/v3/api-docs/planning-service")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://planning-service"))

                .route("openapi-sponsors", r -> r
                        .path("/v3/api-docs/sponsors")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://sponsors"))

                .route("openapi-feedback", r -> r
                        .path("/v3/api-docs/feedback")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://feedback"))

                .route("openapi-fidelite", r -> r
                        .path("/v3/api-docs/fidelite")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/v3/api-docs")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://fidelite"))

                .route("openapi-logistique", r -> r
                        .path("/v3/api-docs/logistique")
                        .filters(f -> f
                                .removeRequestHeader("Accept-Encoding")
                                .setPath("/openapi.json")
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, body) -> Mono.just(rewriteOpenApiForGateway(body, "/", objectMapper))))
                        .uri("lb://logistique"))

                // ==================== Routes métier des microservices ====================
                // 1. Feedback & Intervenants (avant /events/** pour /events/{id}/feedback)
                .route("feedback", r -> r
                        .path("/events/*/feedback", "/events/*/feedback/**", "/speakers", "/speakers/**", "/assignments", "/assignments/**")
                        .uri("lb://feedback"))

                // 2. Événements & Inscriptions
                .route("evenements-service", r -> r
                        .path("/events", "/events/**", "/registrations", "/registrations/**", "/api/evenements/**")
                        .uri("lb://evenements-service"))

                // 3. Compétitions & Équipes
                .route("competitionEquipe", r -> r
                        .path("/Competitions&Equipes/**")
                        .uri("lb://competitionEquipe"))

                // 4. Planning des Salles
                .route("planning-service", r -> r
                        .path("/api/planning/**", "/api/salles/**")
                        .uri("lb://planning-service"))

                // 5. Sponsors & Conventions
                .route("sponsors", r -> r
                        .path("/api/sponsors", "/api/sponsors/**", "/api/packs", "/api/packs/**", "/api/conventions", "/api/conventions/**")
                        .uri("lb://sponsors"))

                // 6. Fidélité & Récompenses
                .route("fidelite", r -> r
                        .path("/loyalty", "/loyalty/**", "/rewards", "/rewards/**")
                        .uri("lb://fidelite"))

                // 7. Logistique & Stands
                .route("logistique", r -> r
                        .path("/api/logistique/**")
                        .uri("lb://logistique"))

                .build();
    }

    private String rewriteOpenApiForGateway(String body, String serverBasePath, ObjectMapper objectMapper) {
        if (body == null || body.isBlank()) {
            return body;
        }
        try {
            JsonNode rootNode = objectMapper.readTree(body);
            if (!(rootNode instanceof ObjectNode root)) {
                return body;
            }
            // Dirige "Try it out" vers la Gateway (URL relative = fonctionne en localhost ou IP réseau)
            ArrayNode servers = objectMapper.createArrayNode();
            ObjectNode gatewayServer = objectMapper.createObjectNode();
            gatewayServer.put("url", serverBasePath);
            gatewayServer.put("description", "API Gateway");
            servers.add(gatewayServer);
            root.set("servers", servers);

            // Ajoute l'authentification directe Keycloak (Client Credentials) + Bearer JWT dans Swagger UI
            ObjectNode components = root.has("components") && root.get("components").isObject()
                    ? (ObjectNode) root.get("components")
                    : root.putObject("components");
            ObjectNode securitySchemes = components.has("securitySchemes") && components.get("securitySchemes").isObject()
                    ? (ObjectNode) components.get("securitySchemes")
                    : components.putObject("securitySchemes");

            // Force l'URL relative via la Gateway pour que Authorize fonctionne en local, Radmin VPN et KillerCoda
            ObjectNode oauth = objectMapper.createObjectNode();
            oauth.put("type", "oauth2");
            oauth.put("description", "Connexion directe Keycloak via la Gateway (coller uniquement votre Client Secret)");
            ObjectNode flows = oauth.putObject("flows");
            ObjectNode clientCreds = flows.putObject("clientCredentials");
            clientCreds.put("tokenUrl", "/realms/events/protocol/openid-connect/token");
            clientCreds.putObject("scopes");
            securitySchemes.set("keycloakOAuth", oauth);

            if (!securitySchemes.has("bearerAuth")) {
                ObjectNode bearer = objectMapper.createObjectNode();
                bearer.put("type", "http");
                bearer.put("scheme", "bearer");
                bearer.put("bearerFormat", "JWT");
                bearer.put("description", "Optionnel : coller un Access Token JWT (eyJhbGci...)");
                securitySchemes.set("bearerAuth", bearer);
            }

            ArrayNode security = root.has("security") && root.get("security").isArray()
                    ? (ArrayNode) root.get("security")
                    : root.putArray("security");
            boolean hasOAuth = false;
            boolean hasBearer = false;
            for (JsonNode item : security) {
                if (item.has("keycloakOAuth")) hasOAuth = true;
                if (item.has("bearerAuth")) hasBearer = true;
            }
            if (!hasOAuth) {
                ObjectNode oauthReq = objectMapper.createObjectNode();
                oauthReq.putArray("keycloakOAuth");
                security.add(oauthReq);
            }
            if (!hasBearer) {
                ObjectNode bearerReq = objectMapper.createObjectNode();
                bearerReq.putArray("bearerAuth");
                security.add(bearerReq);
            }

            // Si un microservice définit "security" au niveau d'un endpoint (ex: fidelite -> bearerAuth),
            // on ajoute aussi keycloakOAuth pour que la connexion OAuth2 de Swagger envoie le token partout.
            if (root.has("paths") && root.get("paths").isObject()) {
                root.get("paths").fields().forEachRemaining(pathEntry -> {
                    if (pathEntry.getValue().isObject()) {
                        pathEntry.getValue().fields().forEachRemaining(opEntry -> {
                            JsonNode opNode = opEntry.getValue();
                            if (opNode.isObject() && opNode.has("security") && opNode.get("security").isArray()) {
                                ArrayNode opSec = (ArrayNode) opNode.get("security");
                                boolean opHasOAuth = false;
                                for (JsonNode item : opSec) {
                                    if (item.has("keycloakOAuth")) {
                                        opHasOAuth = true;
                                        break;
                                    }
                                }
                                if (!opHasOAuth) {
                                    ObjectNode oauthReq = objectMapper.createObjectNode();
                                    oauthReq.putArray("keycloakOAuth");
                                    opSec.add(oauthReq);
                                }
                            }
                        });
                    }
                });
            }
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            return body;
        }
    }
}
