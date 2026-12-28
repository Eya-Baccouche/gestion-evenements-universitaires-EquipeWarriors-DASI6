# Gestion des Événements Universitaires

> **Module :** Architecture Web Distribuée (AWD) — ESPRIT 4DAS6 (2026-2027)  
> **Équipe :** **Warriors** — Eya Baccouche · Rayen Amri · Youssef Saibi · Eya Ben Saber · Hana Abidi · Amal Barhoumi

---

## 1. Présentation du Projet

**Gestion des Événements Universitaires** est une plateforme distribuée dédiée à la gestion des événements académiques et parascolaires (conférences, hackathons, compétitions, ateliers et forums partenaires).

Elle couvre les besoins des acteurs du campus (**Étudiants / Participants**, **Organisateurs / Administrateurs**, **Intervenants / Jurys** et **Sponsors / Partenaires**) :
* Création, publication et suivi des inscriptions aux événements.
* Organisation de compétitions et hackathons, formation d'équipes (*Smart Matching* multi-rôles), soumission de projets et évaluation pondérée par les jurys.
* Planification des salles et détection des conflits horaires.
* Gestion des packs de sponsoring, conventions et suivi des partenaires.
* Affectation des intervenants/jurys et collecte des avis de satisfaction.
* Programme de fidélité et gamification (points d'engagement, classements et récompenses).
* Gestion partagée du stock matériel et des stands sponsors.

---

## 2. Architecture & Découpage en 7 Microservices

Chaque microservice possède sa propre base de données (*Database-per-Service*) avec persistance polyglotte (MySQL, PostgreSQL, MongoDB) et un microservice partagé en Python (FastAPI) :

| Microservice | Dossier | Responsable | Stack | Base de données | Port local |
| :--- | :--- | :--- | :--- | :---: | :---: |
| **Événements** *(Pivot)* | [`Backend/evenements`](Backend/evenements) | Eya Ben Saber | Spring Boot | MySQL (`evenements_db`) | `8081` |
| **Compétitions & Équipes** | [`Backend/competitionEquipe`](Backend/competitionEquipe) | Eya Baccouche | Spring Boot | PostgreSQL (`competitions_db`) | `8082` |
| **Sponsors & Partenariats** | [`Backend/sponsors`](Backend/sponsors) | Rayen Amri | Spring Boot | MySQL (`sponsors_db`) | `8083` |
| **Feedback & Intervenants** | [`Backend/feedback`](Backend/feedback) | Youssef Saibi | Spring Boot | PostgreSQL (`feedbackdb`) | `8084` |
| **Planning des Salles** | [`Backend/planning`](Backend/planning) | Amal Barhoumi | Spring Boot | PostgreSQL (`planning_db`) | `8085` |
| **Fidélité & Récompenses** | [`Backend/fidelite`](Backend/fidelite) | Hana Abidi | Spring Boot | MongoDB (`fidelite`) | `8086` |
| **Logistique & Équipements** | [`Backend/logistique`](Backend/logistique) | **Équipe (Partagé)** | **Python (FastAPI)** | PostgreSQL (`logistique_db`) | `8087` |

### Infrastructure & Outils (ports locaux)

| Composant | Rôle | URL locale |
| :--- | :--- | :--- |
| **Front-end React** | Application web (Nginx) | `http://localhost:3000` |
| **API Gateway** | Point d'entrée unique (`lb://`), sécurité JWT, Swagger unifié | `http://localhost:8090` (`/swagger-ui.html`) |
| **Eureka Server** | Découverte de services | `http://localhost:8761` |
| **Config Server** | Configuration centralisée (Spring Cloud Config) | `http://localhost:8888` (`/application/default`) |
| **Keycloak** | Authentification OIDC / JWT (realm `events`, thème `esprit-campus`) | `http://localhost:9090` |
| **RabbitMQ** | Bus d'événements AMQP + console Management | `http://localhost:15672` (`guest` / `guest`) |
| **Adminer** | Visualisation web des bases PostgreSQL / MySQL | `http://localhost:8088` |
| **PostgreSQL / MySQL / MongoDB** | Bases isolées par microservice | `5434` / `3307` / `27018` |

> Chaque microservice dispose aussi de son propre `README.md` détaillé dans son dossier sous `Backend/`.

---

## 3. Communications Inter-Microservices

* **Synchrones (OpenFeign / HTTPX via Eureka) :** vérification d'un événement parent (`competitionEquipe`, `sponsors`, `feedback`, `logistique` → `evenements-service`), vérification de disponibilité de salle (`evenements-service` → `planning-service`), avec gestion des erreurs au format **Problem Details (RFC 7807)** et réponse `503 Service Unavailable` si un service appelé est arrêté.
* **Asynchrones (RabbitMQ — Topic Exchanges) :**
  * `hackathon.cree` (*Événements* → *Compétitions & Équipes*)
  * `competition.gagnee` (*Compétitions & Équipes* → *Fidélité & Récompenses*)
  * `avis.envoye` (*Feedback & Intervenants* → *Fidélité & Récompenses*)
  * `convention.validee` (*Sponsors* → *Logistique & Équipements*)
  * `materiel.restitue` (*Logistique & Équipements* → *Événements* & *Sponsors*)
  * `evenement.cree` / `evenement.annule` (*Événements* → *Planning*, *Logistique*)

---

## 4. Comptes de Test (Keycloak — Realm `events`)

L'export du realm est disponible dans [`Documentation/events-realm.json`](Documentation/events-realm.json) (identique à `docker/keycloak/events-realm.json`) et importé automatiquement au démarrage de Docker Compose. L'inscription libre (**Créer un compte**) est aussi activée avec le rôle par défaut `ETUDIANT` / `PARTICIPANT`.

| Utilisateur | Mot de passe | Rôles | Usage |
| :--- | :--- | :--- | :--- |
| `admin-warriors` | `admin123` | `ADMIN`, `ORGANISATEUR`, `JURY`, `SPONSOR`, `ETUDIANT` | Accès complet |
| `organisateur` | `orga123` | `ORGANISATEUR` | Création d'événements, compétitions, clôture podium, annonces |
| `etudiant` | `etudiant123` | `ETUDIANT`, `PARTICIPANT` | Inscriptions, équipes, avis, points fidélité (test `403` sur actions admin/orga) |
| `jury` | `jury123` | `JURY` | Évaluation des projets de compétition |
| `sponsor` | `sponsor123` | `SPONSOR` | Gestion des packs et conventions partenaires |
| `admin` *(console Keycloak)* | `admin` | Admin Master | Administration Keycloak (`http://localhost:9090`) |

---

## 5. Lancement & Déploiement Cloud

### A. Lancement local avec Docker Compose
1. Depuis la racine du dépôt, lancer l'ensemble de la stack (bases, Keycloak, RabbitMQ, Eureka, Config Server, 7 microservices, API Gateway, Front-end et Adminer) :
   ```bash
   docker compose up -d --build
   ```
   *(Les JAR Java peuvent être regénérés via `mvn clean package -DskipTests` dans chaque dossier `Backend/<service>` si le code source a été modifié.)*
2. Vérifier que les services sont `UP` sur Eureka (`http://localhost:8761`).
3. Ouvrir le Front-end (`http://localhost:3000`) ou le Swagger unifié (`http://localhost:8090/swagger-ui.html`), ou importer la collection Postman [`Documentation/Warriors_Events_Postman_Collection.json`](Documentation/Warriors_Events_Postman_Collection.json).

### B. Déploiement Cloud (Microsoft Azure + Docker Hub + HTTPS)
L'application complète (17 conteneurs) est également déployée sur une **VM Linux Microsoft Azure** (*Austria East*) à partir des images publiées sur Docker Hub (`baccoucheeya/warriors-*`), orchestrée par [`docker-compose.cloud.yml`](docker-compose.cloud.yml) et exposée en **HTTPS** via un reverse-proxy [`Caddy`](docker/caddy/Caddyfile) (certificat Let's Encrypt) :
* **Application Front-end :** [https://esprit-events-warriors.austriaeast.cloudapp.azure.com](https://esprit-events-warriors.austriaeast.cloudapp.azure.com)
* **Keycloak :** [https://esprit-events-warriors.austriaeast.cloudapp.azure.com/auth](https://esprit-events-warriors.austriaeast.cloudapp.azure.com/auth)
* **Swagger unifié :** [https://esprit-events-warriors.austriaeast.cloudapp.azure.com/swagger-ui.html](https://esprit-events-warriors.austriaeast.cloudapp.azure.com/swagger-ui.html)

> **Remarque :** La VM est arrêtée en dehors des tests. Merci d'envoyer un mail à [Eya.Baccouche@esprit.tn](mailto:Eya.Baccouche@esprit.tn) pour la démarrer avant d'ouvrir le lien.

---

## 6. Scénarios de Test & Validation

1. **Sécurité (`401` et `403`) :**
   * Appel sans jeton sur `GET http://localhost:8090/Competitions&Equipes/api/competitions` → `401 Unauthorized`.
   * Appel avec le jeton `etudiant` (`ROLE_ETUDIANT`) sur `POST http://localhost:8090/Competitions&Equipes/api/competitions` → `403 Forbidden` (format `ProblemDetail`).
2. **Synchrone OpenFeign & indisponibilité (`503`) :**
   * Appel sur `GET http://localhost:8090/Competitions&Equipes/api/competitions/evenements` → `200 OK` (liste récupérée depuis `evenements-service` via Eureka).
   * Arrêt du service (`docker stop evenements`) puis nouvel appel → `503 Service Unavailable` propre au format `ProblemDetail` (pas de crash 500).
3. **Asynchrone RabbitMQ :**
   * Déposer un avis dans *Intervenants & Avis* (`POST /events/1/feedback`) → crédit automatique de points dans *Fidélité & Récompenses* (`GET /loyalty/me`).
   * Clôturer une compétition (`PUT /Competitions&Equipes/api/competitions/1/cloturer`) → publication `competition.gagnee` vers *Fidélité*.
   * Accepter une convention dans *Sponsors* → attribution d'un stand dans *Logistique (Python/FastAPI)*.

---

## 7. Écarts par rapport à la Validation 1

* **Ajout de Spring Cloud Config Server (`Backend/config-server`) :** centralisation de la configuration commune (`application.yml`), non prévu en V1 et ajouté en V2.
* **Déploiement Cloud Azure + HTTPS (Caddy) :** mise en ligne sur une VM Azure avec certificat TLS automatique Let's Encrypt et images Docker Hub.
* **Thème Keycloak personnalisé (`esprit-campus`) et rôles unifiés :** ajout d'un thème de connexion/inscription ESPRIT et alignement des rôles (`ADMIN`, `ORGANISATEUR`, `ETUDIANT`, `PARTICIPANT`, `JURY`, `SPONSOR`) avec auto-attribution `ETUDIANT`/`PARTICIPANT` à l'inscription.
* **Données de démonstration automatiques :** ajout de seeders idempotents dans tous les microservices pour que l'application soit immédiatement utilisable après un `docker compose up`.
* **Uniformisation de la gestion d'erreurs (`ProblemDetail`) :** standardisation des réponses d'erreur (400, 401, 403, 404, 409, 503) sur `competitionEquipe` et intégration avec le Front-end.

---

## 8. Structure du Dépôt

```text
gestion-evenements-universitaires/
├── Backend/
│   ├── eureka-server/        # Serveur de découverte Netflix Eureka (8761)
│   ├── api-gateway/          # Spring Cloud Gateway, JWT & Swagger unifié (8090)
│   ├── config-server/        # Serveur de configuration centralisée (8888)
│   ├── evenements/           # Microservice Événements (Spring Boot / MySQL, 8081)
│   ├── competitionEquipe/    # Microservice Compétitions & Équipes (Spring Boot / PostgreSQL, 8082)
│   ├── sponsors/             # Microservice Sponsors & Partenariats (Spring Boot / MySQL, 8083)
│   ├── feedback/             # Microservice Feedback & Intervenants (Spring Boot / PostgreSQL, 8084)
│   ├── planning/             # Microservice Planning des Salles (Spring Boot / PostgreSQL, 8085)
│   ├── fidelite/             # Microservice Fidélité & Récompenses (Spring Boot / MongoDB, 8086)
│   └── logistique/           # Microservice partagé Logistique (Python FastAPI / PostgreSQL, 8087)
├── docker/
│   ├── caddy/                # Reverse-proxy HTTPS (Let's Encrypt) pour Azure
│   ├── keycloak/             # Realm OIDC (events-realm.json) et thème esprit-campus
│   ├── mysql/                # Script d'initialisation des bases MySQL
│   └── postgres/             # Script d'initialisation des bases PostgreSQL
├── Documentation/
│   ├── Diagrams/             # Diagrammes UML, architecture et séquences
│   ├── Presentation/         # Supports de soutenance
│   ├── events-realm.json     # Export du realm Keycloak
│   └── Warriors_Events_Postman_Collection.json  # Collection Postman
├── Frontend/                 # Application React (Vite + Tailwind CSS + Keycloak, 3000)
├── docker-compose.yml        # Orchestration locale complète
├── docker-compose.cloud.yml  # Orchestration Cloud (Azure + Docker Hub + HTTPS)
└── README.md                 # Documentation globale du projet
```
