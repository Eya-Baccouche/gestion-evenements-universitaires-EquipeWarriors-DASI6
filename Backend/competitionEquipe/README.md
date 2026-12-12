# Microservice Compétitions & Équipes (`competitionEquipe`)

- **Responsable :** Eya Baccouche (4DAS6 - ESPRIT)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud 2023.0.1 (Eureka Client, OpenFeign), Spring AMQP (RabbitMQ), Java 17/21, Spring Data JPA, PostgreSQL, Hibernate, Bean Validation, Lombok, Actuator, Swagger UI (SpringDoc OpenAPI).
- **Rôle :** Gestion complète des hackathons et compétitions universitaires : création des concours, gestion des équipes et codes d'invitation, Smart Matching pour candidats solos, soumission des projets (GitHub & démo), notation pondérée des jurys et communications inter-microservices.

---

## Ce qui a été réalisé dans ce microservice

### 1. Modélisation & Persistance (PostgreSQL)
* **7 Entités JPA relationnelles** couvrant tout le cycle de vie du hackathon :
  * `Competition` : Paramétrage du concours, dates prévues (`dateDebut`, `dateFin`), date effective de clôture (`dateCloture`), capacité, tailles d'équipe, coefficients de notation et référence logique `evenementId`.
  * `Equipe` : Nom unique, code d'invitation (8 caractères), leader, table attribuée, score final et classement.
  * `MembreEquipe` : Rôle technique (`LEADER`, `DEVELOPPEUR_BACKEND`, `DEVELOPPEUR_FRONTEND`, `DESIGNER_UI_UX`, `DATA_SCIENTIST`…) et date d'adhésion.
  * `CandidatureSolo` : Profil, compétences et multi-sélection des rôles souhaités pour un étudiant sans équipe.
  * `Projet` : Dépôt GitHub du code source et lien de présentation/démo.
  * `Evaluation` : Notes des jurys (Innovation, Technique, Pitch sur 20), note globale pondérée et feedback détaillé.
  * `Annonce` : Alertes et communication en temps réel (`INFO`, `URGENT`, `DEADLINE`, `LOGISTIQUE`).
* **4 Énumérations :** `StatutCompetition`, `RoleEquipe`, `StatutMatching`, `TypeAnnonce`.
* Génération automatique du schéma sous PostgreSQL (`competitions_db`) avec sérialisation JSON propre (`@JsonIgnoreProperties`).

### 2. Validation & DTOs (Data Transfer Objects)
* **DTOs métier :** `CompetitionDTO`, `EquipeDTO`, `ProjetDTO`, `EvaluationDTO`, `CandidatureSoloDTO`, `AnnonceDTO`.
* **DTOs inter-microservices :** `EvenementDTO`, `InscriptionDTO` (OpenFeign), `CompetitionTermineeEvent` (RabbitMQ Producer) et `HackathonCreeEvent` (RabbitMQ Consumer).
* Sécurisation des entrées grâce à **Bean Validation** (`@NotBlank`, `@NotNull`, `@NotEmpty`, bornes des notes entre 0 et 20, tailles d'équipe valides).

### 3. Logique Métier & Algorithmes
* **Algorithme de Smart Matching :** Recommande automatiquement aux étudiants solos les équipes ayant des places libres et recherchant au moins un de leurs rôles souhaités.
* **Notation pondérée par les jurys :** Calcul automatique de la note globale selon les coefficients dynamiques de la compétition :
  $$\text{Note Globale} = \frac{\text{Innovation} \times c_1 + \text{Technique} \times c_2 + \text{Pitch} \times c_3}{c_1 + c_2 + c_3}$$
* **Gestion des équipes :** Génération de codes d'invitation uniques à 8 caractères et contrôle d'unicité (un étudiant par équipe par compétition).
* **Clôture & Podium :** Passage au statut `TERMINEE`, enregistrement de l'horodatage réel `dateCloture`, protection contre la double clôture (`409 Conflict`), identification de l'équipe gagnante par meilleur score final et publication de l'événement de victoire.

### 4. Architecture Distribuée & Communications Inter-Microservices
* **Découverte de services (Eureka Client) :** Enregistrement automatique sous le nom logique `competitionEquipe` via `@EnableDiscoveryClient`.
* **Communication Synchrone — Spring Cloud OpenFeign (`competitionEquipe` → `evenements-service`) :**
  * Client déclaratif `EvenementClient` (`@FeignClient(name = "evenements-service")`) avec découverte dynamique via Eureka, activé par `@EnableFeignClients`.
  * Validation bloquante de l'existence de l'événement parent avant toute création de compétition (`POST /api/competitions` avec gestion `FeignException` → `404 Not Found` / `503 Service Unavailable`).
  * Endpoints d'interrogation temps réel : `GET /api/competitions/evenements`, `GET /api/competitions/evenements/{id}`, `GET /api/competitions/{id}/evenement` et vérification d'inscription `GET /api/competitions/{id}/inscriptions/{etudiantId}`.
* **Communication Asynchrone — RabbitMQ (Producer & Consumer) :**
  * Configuration AMQP dans `RabbitMQConfig` (`Jackson2JsonMessageConverter` avec `ObjectMapper` Spring et `TypePrecedence.INFERRED` pour la désérialisation inter-services).
  * **Producer (`competitionEquipe` → `fidelite`) :** `TopicExchange` `evenements`, queue durable `fidelite.queue`, clé de routage `competition.gagnee`. `CompetitionProducer` publie `CompetitionTermineeEvent` (`evenementId`, `dateCloture`, `participantIds`, équipe gagnante) lors de `cloturerCompetition(id)` afin que le microservice `fidelite` crédite automatiquement les points de victoire.
  * **Consumer (`evenements-service` → `competitionEquipe`) :** `TopicExchange` `evenements.topic`, queue durable `competitions.hackathon.cree.queue`, clé de routage `hackathon.cree`. `HackathonConsumer` (`@RabbitListener`) consomme `HackathonCreeEvent` et crée automatiquement la compétition correspondante (`statut = PLANIFIEE`) avec garde d'idempotence (`existsByEvenementId`).

### 5. API REST, Swagger UI & Modélisation UML
* **20 Endpoints REST** répartis sur 6 contrôleurs (`CompetitionController`, `EquipeController`, `ProjetController`, `EvaluationController`, `SmartMatchingController`, `AnnonceController`).
* Documentation interactive **Swagger UI (SpringDoc OpenAPI)** accessible sur `/Competitions&Equipes/swagger-ui.html`.
* Diagrammes UML métier : [`competitions-classe.png`](../../Documentation/Diagrams/competitions-classe.png) et [`competitions-sequence.png`](../../Documentation/Diagrams/competitions-sequence.png).

---

## Comment lancer le microservice ?

### Prérequis
* **PostgreSQL** actif (base `competitions_db`).
* **Eureka Server** démarré pour l'enregistrement dynamique.
* **RabbitMQ** démarré pour la publication des événements asynchrones.

### Lancement
1. Importer `pom.xml` comme projet Maven dans IntelliJ IDEA (**Maven > Reload Project**).
2. Exécuter la classe principale `CompetitionsApplication.java` (ou `mvn spring-boot:run`).
3. Accéder à Swagger UI via le context-path `/Competitions&Equipes/swagger-ui.html` ou appeler les routes à travers l'**API Gateway** (avec un token JWT Keycloak).
