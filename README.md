# Gestion des Événements Universitaires

> **Module :** Architecture Web Distribuée (AWD) — ESPRIT 4DAS6 (2026-2027)  
> **Équipe :** **Warriors** — Eya Baccouche · Rayen Amri · Youssef Saibi · Eya Ben Saber · Hana Abidi · Amal Barhoumi

---

## 1. Présentation du Projet

**Gestion des Événements Universitaires** est une plateforme distribuée dédiée au pilotage complet du cycle de vie des événements académiques et parascolaires (conférences, hackathons, compétitions, ateliers et forums partenaires).

La plateforme couvre les besoins de l'ensemble des acteurs du campus (**Étudiants / Participants**, **Organisateurs / Administrateurs**, **Intervenants / Jurys** et **Sponsors / Partenaires**) :
* Création, publication et suivi des jauges d'inscription aux événements.
* Organisation de compétitions et hackathons, formation d'équipes (*Smart Matching* multi-rôles), soumission de projets et évaluation pondérée par les jurys.
* Planification des salles et détection des conflits horaires.
* Gestion des packs de sponsoring, conventions et suivi des partenaires.
* Affectation des intervenants/jurys et collecte des avis de satisfaction.
* Programme de fidélité et gamification (points d'engagement, classements et récompenses).
* Gestion partagée de la logistique matérielle et des stands sponsors.

---

## 2. Architecture & Découpage en 7 Microservices

Le système applique le pattern ***Database-per-Service*** avec une **persistance polyglotte** (MySQL, PostgreSQL, MongoDB) et une architecture backend polyglotte (**Java / Spring Boot** et **Python / FastAPI**) :

| Microservice | Dossier | Responsable | Stack Backend | Base de Données | Rôle Clé |
| :--- | :--- | :--- | :--- | :---: | :--- |
| **Événements** *(Pivot)* | [`Backend/evenements`](Backend/evenements) | Eya Ben Saber | Spring Boot | **MySQL** | Cycle de vie des événements, inscriptions et contrôle des jauges. |
| **Compétitions & Équipes** | [`Backend/competitionEquipe`](Backend/competitionEquipe) | Eya Baccouche | Spring Boot | **PostgreSQL** | Hackathons, équipes, Smart Matching solo, projets, jurys et annonces. |
| **Sponsors & Partenariats** | [`Backend/sponsors`](Backend/sponsors) | Rayen Amri | Spring Boot | **MySQL** | Packs partenaires, conventions et démarchage bilatéral. |
| **Feedback & Intervenants** | [`Backend/feedback`](Backend/feedback) | Youssef Saibi | Spring Boot | **PostgreSQL** | Disponibilités des speakers/jurys, affectations et recueil des avis. |
| **Fidélité & Récompenses** | [`Backend/fidelite`](Backend/fidelite) | Hana Abidi | Spring Boot | **MongoDB** | Gamification, historique des points d'engagement NoSQL et récompenses. |
| **Planning des Salles** | [`Backend/planning`](Backend/planning) | Amal Barhoumi | Spring Boot | **PostgreSQL** | Réservations d'espaces et détection des conflits horaires (`tsrange`). |
| **Logistique & Équipements** | [`Backend/logistique`](Backend/logistique) | **Équipe (Commun)** | **Python (FastAPI)** | **PostgreSQL** | Gestion du stock matériel partagé (kits IoT, micros) et des stands. |

> Chaque microservice dispose de son propre `README.md` détaillé dans son dossier respectif sous `Backend/`.

---

## 3. Socle Commun d'Infrastructure, Sécurité & Documentation

L'écosystème technique repose sur **Spring Cloud**, **Keycloak**, **RabbitMQ**, **OpenAPI / Swagger** et **Docker** :

* **Service Discovery ([`Backend/eureka-server`](Backend/eureka-server)) :** Netflix Eureka Server assurant l'enregistrement dynamique et le suivi de santé (*heartbeats*) de tous les microservices Java et Python.
* **API Gateway ([`Backend/api-gateway`](Backend/api-gateway)) :** Spring Cloud Gateway servant de point d'entrée unique :
  * Routage dynamique `lb://<service-id>` vers les 7 microservices via Eureka.
  * Sécurisation centralisée en **OAuth2 Resource Server (JWT)** adossée à Keycloak (`jwk-set-uri`) + proxy OIDC (`/realms/**`).
  * **Portail Swagger / OpenAPI unifié** (`/swagger-ui.html`) agrégeant la documentation des 7 microservices avec bouton **Authorize** (OAuth 2.0 `Client Credentials` et `Bearer JWT`) fonctionnel en local et à distance.
* **Sécurité & IAM (Keycloak) :** Authentification OAuth 2.0 / OpenID Connect, gestion centralisée du realm **`events`** (`docker/keycloak/events-realm.json`) et sécurisation directe (*Resource Server*) au niveau des microservices.
* **Config Server ([`Backend/config-server`](Backend/config-server)) :** Spring Cloud Config Server pour la centralisation des configurations applicatives.
* **Message Broker (RabbitMQ) :** Bus d'événements AMQP (`TopicExchange`) assurant le découplage asynchrone inter-services.
* **Front-end :** Application web unique développée avec **React (Vite)** consommant l'API Gateway.

---

## 4. Communications Inter-Microservices

Les échanges entre microservices combinent deux modes complémentaires :

* **Communications Synchrones (HTTP / REST via OpenFeign / HTTPX + Eureka) :** validations bloquantes et récupération temps réel (vérification d'un événement parent depuis *Compétitions*, *Sponsors*, *Feedback* ou *Logistique*, contrôle des salles dans *Planning*, vérification d'inscription étudiant).
* **Communications Asynchrones (RabbitMQ — Topic Exchanges) :** propagation événementielle sans couplage :
  * `hackathon.cree` (*Événements* → *Compétitions & Équipes*)
  * `competition.gagnee` (*Compétitions & Équipes* → *Fidélité & Récompenses*)
  * `convention.validee` (*Sponsors* → *Logistique & Équipements*)
  * `materiel.restitue` (*Logistique & Équipements* → *Événements* & *Sponsors*)
  * `evenement.cree` / `evenement.annule` (*Événements* → *Planning*, *Logistique*)

---

## 5. Conteneurisation & Orchestration (Docker / Docker Compose)

L'ensemble de la plateforme est orchestré par [`docker-compose.yml`](docker-compose.yml) selon le principe **1 conteneur = 1 service** :

* **Images officielles Docker Hub (Bases & Infra) :** PostgreSQL (initialisation automatique des bases isolées via `docker/postgres/init-databases.sql`), MySQL (`docker/mysql/init-databases.sql`), MongoDB, RabbitMQ Management et Keycloak (import automatique de `docker/keycloak/events-realm.json` et volume persistant).
* **Microservices applicatifs :** chaque microservice Spring Boot dispose d'un `Dockerfile` standard basé sur `eclipse-temurin:17` empaquetant son archive `.jar` (`0.0.1-SNAPSHOT`) ; le microservice *Logistique* utilise une image légère `python:3.11-slim`.

### Démarrage rapide avec Docker Compose
1. Générer les archives `.jar` des microservices Java via Maven (`clean` puis `install`, tests ignorés si les bases ne sont pas démarrées).
2. Lancer la stack complète depuis la racine du dépôt :
   ```powershell
   docker compose up -d --build
   ```
3. Vérifier l'enregistrement des services sur le tableau de bord **Eureka**, puis tester l'ensemble des APIs via le **portail Swagger unifié** de l'API Gateway (`/swagger-ui.html`).

---

## 6. Structure du Dépôt

```text
gestion-evenements-universitaires/
├── Backend/
│   ├── eureka-server/        # Serveur de découverte Netflix Eureka
│   ├── api-gateway/          # Passerelle Spring Cloud Gateway, Keycloak JWT & Swagger unifié
│   ├── config-server/        # Serveur de configuration centralisée
│   ├── evenements/           # Microservice Événements (Spring Boot / MySQL)
│   ├── competitionEquipe/    # Microservice Compétitions & Équipes (Spring Boot / PostgreSQL)
│   ├── sponsors/             # Microservice Sponsors & Partenariats (Spring Boot / MySQL)
│   ├── feedback/             # Microservice Feedback & Intervenants (Spring Boot / PostgreSQL)
│   ├── fidelite/             # Microservice Fidélité & Récompenses (Spring Boot / MongoDB)
│   ├── planning/             # Microservice Planning des Salles (Spring Boot / PostgreSQL)
│   └── logistique/           # Microservice Logistique & Équipements (Python FastAPI / PostgreSQL)
├── docker/
│   ├── keycloak/             # Structure du realm OIDC (events-realm.json)
│   ├── mysql/                # Script d'initialisation des bases MySQL
│   └── postgres/             # Script d'initialisation des bases PostgreSQL
├── Documentation/
│   └── Diagrams/             # Diagrammes UML et architecture globale
├── Frontend/                 # Application front-end React (Vite)
├── docker-compose.yml        # Orchestration multi-conteneurs de la plateforme
└── README.md                 # Documentation globale du projet
```

---

## 7. Diagrammes du Projet

Tous les diagrammes de conception et d'architecture sont disponibles dans [`Documentation/Diagrams/`](Documentation/Diagrams) :

* [Architecture Technique](Documentation/Diagrams/architecture-technique.png) — *Vue globale des composants (Gateway, Eureka, Keycloak, RabbitMQ et microservices)*
* [Diagramme de Classes Global](Documentation/Diagrams/class-diagram.png) — *Modèle conceptuel métier des entités et relations*
* [Diagramme de Cas d'Utilisation](Documentation/Diagrams/Use_Case.png) — *Acteurs et fonctionnalités principales de la plateforme*
* [Communications Synchrones](Documentation/Diagrams/communications-synchrones.png) — *Appels REST inter-services via OpenFeign*
* [Communications Asynchrones](Documentation/Diagrams/communications-asynchrones.png) — *Flux événementiels publiés et consommés via RabbitMQ*

---

## 8. Organisation Git de l'Équipe

* Chaque membre développe son microservice sur sa propre branche dédiée avant fusion par Pull Request vers `main`.
* La documentation spécifique à chaque service (endpoints, entités, sécurité, lancement local et Docker) est maintenue dans `Backend/<nom-du-service>/README.md`.
