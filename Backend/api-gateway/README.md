# API Gateway (Point d'Entrée Unique & Sécurité Keycloak)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud Gateway 2023.0.1, Netflix Eureka Client, Spring Cloud LoadBalancer, Spring Security (WebFlux), OAuth2 Resource Server (Keycloak / JWT), SpringDoc OpenAPI (WebFlux UI), Spring Boot Actuator, Java 17/21.
- **Rôle :** Passerelle d'API centralisée assurant le routage dynamique vers tous les microservices enregistrés dans Eureka, la sécurisation globale via tokens JWT émis par Keycloak et l'agrégation de la documentation Swagger / OpenAPI.

---

## Fonctionnalités Clés

1. **Point d'Entrée Unique :** Les clients (Front-end React, Postman) appellent uniquement l'API Gateway sans connaître les adresses internes des microservices.
2. **Découverte Dynamique & Load Balancing :** Résolution automatique des instances enregistrées dans **Eureka Server** via les routes `RouteLocator` (`ApiGatewayApplication.java`) et la découverte dynamique (`spring.cloud.gateway.discovery.locator.enabled=true`).
3. **Sécurisation Centralisée avec Keycloak (OAuth2 Resource Server / JWT) :**
   * Configuration réactive dans `SecurityConfig` (`@EnableWebFluxSecurity`).
   * Validation automatique de la signature et de l'expiration des tokens JWT délivrés par le realm **`events`** de Keycloak (`jwk-set-uri`).
   * Accès public autorisé pour `/eureka/**`, `/actuator/**`, `/swagger-ui/**`, `/webjars/**` et `/v3/api-docs/**` ; toutes les autres requêtes exigent un token Bearer valide (`401 Unauthorized` sans token, `200 OK` avec token valide).
4. **Portail Swagger / OpenAPI Unifié :**
   * Accessible via `/swagger-ui.html` sur la Gateway.
   * Expose l'ensemble des **7 microservices** dans le menu déroulant : **Compétitions & Équipes**, **Événements & Inscriptions**, **Planning des Salles**, **Sponsors & Conventions**, **Feedback & Intervenants**, **Fidélité & Récompenses** et **Logistique & Stands**.
   * Réécrit automatiquement les serveurs OpenAPI vers la Gateway et active le bouton **Authorize** (Bearer JWT Keycloak) pour tester les endpoints directement depuis Swagger UI.

---

## Routage Configuré

* **Routes métier (`ApiGatewayApplication.java`) :** routage dynamique `lb://<service-id>` vers `evenements-service`, `competitionEquipe`, `feedback`, `fidelite`, `sponsors`, `planning-service` et `logistique`.
* **Routes OpenAPI (`/v3/api-docs/<service>`) :** agrégation centralisée des schémas OpenAPI de chaque microservice.
* **Découverte automatique via Eureka :** `spring.cloud.gateway.discovery.locator.enabled=true` reste actif en secours pour tout autre service enregistré dans Eureka.

---

## Comment lancer et tester l'API Gateway ?

### Ordre de démarrage recommandé
1. **Keycloak** (realm `events`, client `api-gateway` avec *Client authentication* activé et *Service accounts roles* coché).
2. **Eureka Server**.
3. **Microservices métier** enregistrés dans Eureka (`evenements`, `competitionEquipe`, `feedback`, `fidelite`, `sponsors`, `planning`, `logistique`).
4. **API Gateway** (`ApiGatewayApplication.java`).

### Vérification de la sécurité (Postman)
1. **Sans token :** envoyer un `GET` sur une route protégée de la Gateway → réponse attendue **`401 Unauthorized`**.
2. **Avec token Keycloak :** dans l'onglet **Authorization > OAuth 2.0**, configurer le *Grant Type* `Client Credentials` avec le client `api-gateway` et son *Client Secret*, cliquer sur **Get New Access Token > Use Token**, puis relancer la requête → réponse attendue **`200 OK`**.
