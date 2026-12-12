# API Gateway (Point d'Entrée Unique, Sécurité Keycloak & Swagger Unifié)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud Gateway 2023.0.1 (WebFlux / Netty), Netflix Eureka Client, Spring Cloud LoadBalancer, Spring Security (WebFlux), OAuth2 Resource Server (Keycloak / JWT), SpringDoc OpenAPI (WebFlux UI), Spring Boot Actuator, Java 17/21, Docker.
- **Rôle :** Passerelle d'API centralisée assurant le routage dynamique vers les 7 microservices, la validation globale des tokens JWT Keycloak, le proxy OIDC et l'agrégation unifiée de la documentation OpenAPI / Swagger.

---

## Fonctionnalités Clés

1. **Point d'Entrée Unique :** Les clients (Front-end React, Swagger UI, Postman) interrogent uniquement l'API Gateway sans connaître les adresses internes des microservices.
2. **Routage Dynamique & Load Balancing (`ApiGatewayApplication.java`) :**
   * Déclaration centralisée des routes via `@Bean RouteLocator` pointant vers Eureka (`lb://<service-id>`) pour les 7 microservices : `feedback`, `evenements-service`, `competitionEquipe`, `planning-service`, `sponsors`, `fidelite` et `logistique`.
   * Découverte automatique Eureka (`spring.cloud.gateway.discovery.locator.enabled=true`) maintenue en secours.
3. **Sécurisation Centralisée avec Keycloak (`SecurityConfig.java`) :**
   * Configuration réactive `@EnableWebFluxSecurity` en mode **OAuth2 Resource Server (JWT)**.
   * Validation de la signature cryptographique et de l'expiration des tokens JWT du realm **`events`** via `jwk-set-uri` (compatible en local, via VPN et en environnement cloud).
   * Accès public uniquement sur `/eureka/**`, `/actuator/**`, `/realms/**`, `/swagger-ui/**`, `/webjars/**` et `/v3/api-docs/**` ; toute requête métier sans token valide reçoit **`401 Unauthorized`**.
   * **Proxy OIDC (`/realms/**` → Keycloak) :** permet d'obtenir un token directement via l'API Gateway sans contrainte CORS, en local comme à distance.
4. **Portail Swagger / OpenAPI Unifié (`/swagger-ui.html`) :**
   * Agrège les schémas OpenAPI des **7 microservices** (`/v3/api-docs/<service>`, dont `/openapi.json` pour le service FastAPI *Logistique*) dans un menu déroulant unique (*Select a definition*).
   * Réécrit automatiquement la section `servers` vers des chemins relatifs sur la Gateway et injecte le schéma `keycloakOAuth` (`Client Credentials` sur `/realms/events/protocol/openid-connect/token`) + `bearerAuth` sur l'ensemble des endpoints.

---

## Routage Configuré

| Microservice | Préfixes Routés | Destination Eureka | Schéma OpenAPI |
| :--- | :--- | :--- | :--- |
| **Feedback & Intervenants** | `/events/*/feedback/**`, `/speakers/**`, `/assignments/**` | `lb://feedback` | `/v3/api-docs/feedback` |
| **Événements & Inscriptions** | `/events/**`, `/registrations/**`, `/api/evenements/**` | `lb://evenements-service` | `/v3/api-docs/evenements-service` |
| **Compétitions & Équipes** | `/Competitions&Equipes/**` | `lb://competitionEquipe` | `/v3/api-docs/competitionEquipe` |
| **Planning des Salles** | `/api/planning/**`, `/api/salles/**` | `lb://planning-service` | `/v3/api-docs/planning-service` |
| **Sponsors & Conventions** | `/api/sponsors/**`, `/api/packs/**`, `/api/conventions/**` | `lb://sponsors` | `/v3/api-docs/sponsors` |
| **Fidélité & Récompenses** | `/loyalty/**`, `/rewards/**` | `lb://fidelite` | `/v3/api-docs/fidelite` |
| **Logistique & Équipements** | `/api/logistique/**` | `lb://logistique` | `/v3/api-docs/logistique` |

---

## Lancement & Conteneurisation

### Ordre de démarrage recommandé
1. **Keycloak** (realm `events`, client `api-gateway` avec *Client authentication*, *Direct access grants* et *Service accounts roles*).
2. **Eureka Server**.
3. **Microservices métier** enregistrés sur Eureka.
4. **API Gateway** (`ApiGatewayApplication.java` ou conteneur Docker).

### Avec Docker / Docker Compose
1. Générer `target/api-gateway-0.0.1-SNAPSHOT.jar` via Maven (`clean` puis `install`).
2. Construire et démarrer :
   ```powershell
   docker build -t api-gateway ./Backend/api-gateway
   # ou depuis la racine du projet :
   docker compose up -d --build api-gateway
   ```

### Vérification (Swagger & Postman)
* **Sans token :** un `GET` sur une route métier via la Gateway renvoie **`401 Unauthorized`**.
* **Via Swagger unifié (`/swagger-ui.html`) :** cliquer sur **Authorize** → dans `keycloakOAuth`, `client_id` est pré-rempli (`api-gateway`), coller le `Client Secret` Keycloak → **Authorize** → exécuter les endpoints (**`200 OK`**).
* **Via Postman :** onglet **Authorization > OAuth 2.0** (`Client Credentials` ou `Password Credentials`) → **Get New Access Token > Use Token** → **`200 OK`**.
