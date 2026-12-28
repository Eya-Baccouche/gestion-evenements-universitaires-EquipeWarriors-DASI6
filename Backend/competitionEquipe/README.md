# Microservice Compétitions & Équipes (`competitionEquipe`)

- **Responsable :** Eya Baccouche (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud 2023.0.1 (Eureka Client, OpenFeign), Spring Security & OAuth2 Resource Server (Keycloak / JWT), Spring AMQP (RabbitMQ), Spring Data JPA, PostgreSQL, Hibernate, Bean Validation, Lombok, Actuator, SpringDoc OpenAPI / Swagger UI, Java 17/21, Docker.
- **Rôle :** Gestion complète des hackathons et compétitions universitaires : paramétrage des concours, constitution des équipes et codes d'invitation, *Smart Matching* pour candidats solos, soumission des projets, évaluation pondérée par les jurys et communications inter-microservices.

---

## Architecture & Fonctionnalités Réalisées

### 1. Modélisation & Persistance (PostgreSQL — `competitions_db`)
* **7 Entités JPA relationnelles :**
  * `Competition` : paramétrage du concours, dates prévues (`dateDebut`, `dateFin`), date effective de clôture (`dateCloture`), capacité, tailles d'équipe, coefficients de notation et référence logique `evenementId`.
  * `Equipe` : nom unique, code d'invitation (8 caractères), leader, table attribuée, score final et classement.
  * `MembreEquipe` : rôle technique (`LEADER`, `DEVELOPPEUR_BACKEND`, `DEVELOPPEUR_FRONTEND`, `DESIGNER_UI_UX`, `DATA_SCIENTIST`…) et date d'adhésion.
  * `CandidatureSolo` : profil, compétences et multi-sélection des rôles souhaités pour un étudiant sans équipe.
  * `Projet` : dépôt GitHub du code source et lien de présentation/démo.
  * `Evaluation` : notes des jurys (Innovation, Technique, Pitch sur 20), note globale pondérée et feedback détaillé.
  * `Annonce` : alertes et communication en temps réel (`INFO`, `URGENT`, `DEADLINE`, `LOGISTIQUE`).
* **4 Énumérations :** `StatutCompetition`, `RoleEquipe`, `StatutMatching`, `TypeAnnonce`.
* **Validation & DTOs :** DTOs métier dédiés (`CompetitionDTO`, `EquipeDTO`, `ProjetDTO`, `EvaluationDTO`, `CandidatureSoloDTO`, `AnnonceDTO`) et DTOs inter-services sécurisés par Bean Validation (`@NotBlank`, `@NotNull`, bornes 0–20).

### 2. Logique Métier & Algorithmes
* **Smart Matching :** recommande automatiquement aux candidats solos les équipes ayant des places libres et recherchant au moins un de leurs rôles souhaités.
* **Notation pondérée par les jurys :**
  $$\text{Note Globale} = \frac{\text{Innovation} \times c_1 + \text{Technique} \times c_2 + \text{Pitch} \times c_3}{c_1 + c_2 + c_3}$$
* **Clôture idempotente & Podium :** passage au statut `TERMINEE`, enregistrement de `dateCloture`, garde anti-doublon (`409 Conflict`), détermination de l'équipe gagnante et diffusion de l'événement de victoire.

### 3. Sécurité OAuth 2.0 / Keycloak (Resource Server)
* **Protection directe du microservice (`SecurityConfig.java`) :**
  * `@EnableMethodSecurity`, CSRF désactivé (API REST stateless).
  * Accès libre limité aux endpoints techniques (`/actuator/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`).
  * Validation des tokens JWT Keycloak via `jwk-set-uri` sur toutes les routes métier (`401 Unauthorized` sans token, même en contournant l'API Gateway).
* **Configuration OpenAPI (`OpenApiConfig.java`) :** expose directement le bouton **Authorize** (`keycloakOAuth` + `bearerAuth`) dans Swagger UI.

### 4. Communications Inter-Microservices
* **Service Discovery (Eureka Client) :** enregistrement dynamique sous `competitionEquipe` (`@EnableDiscoveryClient`).
* **Synchrone — Spring Cloud OpenFeign (`competitionEquipe` → `evenements-service`) :**
  * Client déclaratif `EvenementClient` (`@FeignClient(name = "evenements-service")`) résolu dynamiquement via Eureka.
  * Validation bloquante de l'existence de l'événement parent à la création (`404 Not Found` / `503 Service Unavailable`).
  * Endpoints temps réel : `GET /api/competitions/evenements`, `GET /api/competitions/evenements/{id}`, `GET /api/competitions/{id}/evenement` et `GET /api/competitions/{id}/inscriptions/{etudiantId}`.
* **Asynchrone — RabbitMQ (Producer & Consumer) :**
  * **Producer (`competitionEquipe` → `fidelite`) :** `TopicExchange` `evenements`, queue durable `fidelite.queue`, clé `competition.gagnee` (`CompetitionTermineeEvent` publié lors de la clôture pour créditer automatiquement les points de victoire).
  * **Consumer (`evenements-service` → `competitionEquipe`) :** `TopicExchange` `evenements.topic`, queue durable `competitions.hackathon.cree.queue`, clé `hackathon.cree` (`HackathonConsumer` crée automatiquement la compétition `PLANIFIEE` avec garde d'idempotence `existsByEvenementId`).

### 5. API REST, Documentation & Modélisation UML
* **20 Endpoints REST** répartis sur 6 contrôleurs (`CompetitionController`, `EquipeController`, `ProjetController`, `EvaluationController`, `SmartMatchingController`, `AnnonceController`) sous le context-path `/Competitions&Equipes`.
* Documentation interactive : `/Competitions&Equipes/swagger-ui.html` (direct) et `/swagger-ui.html` sur l'**API Gateway** (*Competitions & Equipes*).
* Diagrammes UML : [`competitions-classe.png`](../../Documentation/Diagrams/competitions-classe.png) et [`competitions-sequence.png`](../../Documentation/Diagrams/competitions-sequence.png).

---

## Lancement & Conteneurisation

### Prérequis
* **PostgreSQL** (base `competitions_db`), **Eureka Server**, **RabbitMQ** et **Keycloak** (realm `events`).

### Lancement local (IntelliJ / Maven)
1. Importer `pom.xml` comme projet Maven (**Maven > Reload Project**).
2. Exécuter `CompetitionsApplication.java` (ou `mvn spring-boot:run`).

### Conteneurisation (Docker / Docker Compose)
Le [`Dockerfile`](Dockerfile) est basé sur `eclipse-temurin:17` et empaquette `target/competitionEquipe-0.0.1-SNAPSHOT.jar` :
1. Générer le `.jar` via Maven (`clean` puis `install`).
2. Construire et lancer :
   ```powershell
   docker build -t competition-equipe ./Backend/competitionEquipe
   # ou depuis la racine du projet :
   docker compose up -d --build competition-equipe
   ```
