# API Gateway (Point d'Entrée Unique & Sécurité Keycloak)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud Gateway 2023.0.1, Netflix Eureka Client, Spring Cloud LoadBalancer, Spring Security (WebFlux), OAuth2 Resource Server (Keycloak / JWT), Spring Boot Actuator, Java 17/21.
- **Rôle :** Passerelle d'API centralisée assurant le routage dynamique vers tous les microservices enregistrés dans Eureka et la sécurisation globale des accès via tokens JWT émis par Keycloak.

---

## Fonctionnalités Clés

1. **Point d'Entrée Unique :** Les clients (Front-end React, Postman) appellent uniquement l'API Gateway sans connaître les adresses internes des microservices.
2. **Découverte Dynamique & Load Balancing :** Résolution automatique des instances enregistrées dans **Eureka Server** (`spring.cloud.gateway.discovery.locator.enabled=true` et routage `lb://<service-id>`).
3. **Sécurisation Centralisée avec Keycloak (OAuth2 Resource Server / JWT) :**
   * Configuration réactive dans `SecurityConfig` (`@EnableWebFluxSecurity`).
   * Validation automatique de la signature, de l'émetteur (`issuer-uri`) et de l'expiration des tokens JWT délivrés par le realm **`events`** de Keycloak.
   * Accès public autorisé uniquement pour `/eureka/**` et `/actuator/health` ; toutes les autres requêtes exigent un token Bearer valide (`401 Unauthorized` sans token, `200 OK` avec token valide).

---

## Routage Configuré

* **Découverte automatique via Eureka :** `spring.cloud.gateway.discovery.locator.enabled=true` permet de router dynamiquement les requêtes vers l'ensemble des microservices enregistrés dans Eureka (`evenements`, `competitionEquipe`, `feedback`, `fidelite`, `sponsors`, `planning`, `logistique`) via `lb://<service-id>`.
* **Routes directes :** des routes explicites peuvent être ajoutées dans `application.properties` lorsque le *context-path* d'un microservice diffère de son nom enregistré dans Eureka.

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
