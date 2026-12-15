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
* **Sécurité & IAM (Keycloak) :** Authentification **OAuth 2.0 / OpenID Connect (PKCE `S256`)**, gestion centralisée du realm **`events`** (`docker/keycloak/events-realm.json`), thème personnalisé **`esprit-campus`** (`docker/keycloak/themes/esprit-campus/`) par héritage de `keycloak.v2`, rôles par défaut (`ETUDIANT`, `PARTICIPANT`) et sécurisation (*Resource Server*) sur la Gateway et les microservices.
* **Config Server ([`Backend/config-server`](Backend/config-server)) :** Spring Cloud Config Server (mode `native`) centralisant la configuration commune (`/application/default`) et branché en mode `optional` sur l'API Gateway et l'ensemble des microservices Java.
* **Message Broker (RabbitMQ) :** Bus d'événements AMQP (`TopicExchange`) assurant le découplage asynchrone inter-services.
* **Front-end ([`Frontend`](Frontend)) :** Application web moderne **React (Vite + Tailwind CSS)** avec mode clair/sombre, authentification `keycloak-js`, injection automatique du jeton `Bearer` vers l'API Gateway et persistance des routes.
* **Initialisation automatique des données :** Chaque microservice dispose d'un mécanisme idempotent de chargement initial (`DataSeeder` / `data.sql` / `DataInitializer`) afin que toute instance locale ou cloud soit immédiatement prête pour la démonstration sans doublon.

---

## 4. Communications Inter-Microservices

Les échanges entre microservices combinent deux modes complémentaires :

* **Communications Synchrones (HTTP / REST via OpenFeign / HTTPX + Eureka) :** validations bloquantes et récupération temps réel (vérification d'un événement parent depuis *Compétitions*, *Sponsors*, *Feedback* ou *Logistique*, contrôle des salles dans *Planning*, vérification d'inscription étudiant).
* **Communications Asynchrones (RabbitMQ — Topic Exchanges) :** propagation événementielle sans couplage :
  * `hackathon.cree` (*Événements* → *Compétitions & Équipes*)
  * `competition.gagnee` (*Compétitions & Équipes* → *Fidélité & Récompenses*)
  * `avis.envoye` (*Feedback & Intervenants* → *Fidélité & Récompenses*)
  * `convention.validee` (*Sponsors* → *Logistique & Équipements*)
  * `materiel.restitue` (*Logistique & Équipements* → *Événements* & *Sponsors*)
  * `evenement.cree` / `evenement.annule` (*Événements* → *Planning*, *Logistique*)

---

## 5. Conteneurisation & Déploiement Cloud (Docker Hub + Microsoft Azure)

L'ensemble de la plateforme est orchestré selon le principe **1 conteneur = 1 service** :

* **Orchestration locale ([`docker-compose.yml`](docker-compose.yml)) :** déploie les 3 SGBD (PostgreSQL avec `docker/postgres/init-databases.sql`, MySQL avec `docker/mysql/init-databases.sql`, MongoDB), Adminer (visualisation web des bases isolées), RabbitMQ Management, Keycloak (import automatique de `docker/keycloak/events-realm.json` et montage du thème `esprit-campus`), Eureka, Config Server, les 7 microservices, l'API Gateway et le Front-end React/Nginx.
* **Déploiement Cloud sur Microsoft Azure ([`docker-compose.cloud.yml`](docker-compose.cloud.yml)) :**
  * **Infrastructure :** Machine Virtuelle Linux Ubuntu (**Azure VM IaaS**, région *Austria East*) exécutant l'ensemble des 17 conteneurs sur un réseau privé Docker unifié.
  * **Registre Docker Hub :** toutes les images applicatives (infrastructure, 7 microservices et front-end) sont publiées sous `baccoucheeya/warriors-*`.
  * **Sécurisation HTTPS (Caddy + Let's Encrypt) :** un reverse-proxy [`Caddy`](docker/caddy/Caddyfile) gère automatiquement le certificat TLS **HTTPS** et expose de manière unifiée le Front-end (`/`), Keycloak (`/auth`), le portail Swagger (`/swagger-ui.html`), le Config Server (`/config/application/default`) et l'API Gateway (`/api-gw`).
  * **URL publique sécurisée :** [https://esprit-events-warriors.austriaeast.cloudapp.azure.com](https://esprit-events-warriors.austriaeast.cloudapp.azure.com).

> **Remarque :** Pour économiser le crédit Azure, la VM est arrêtée en dehors des tests. Merci d'envoyer un mail à [Eya.Baccouche@esprit.tn](mailto:Eya.Baccouche@esprit.tn) pour la démarrer avant d'ouvrir le lien.

---

## 6. Guide de Test & Validation

### A. Tester directement sur l'environnement Cloud (Azure HTTPS)
1. Ouvrir [https://esprit-events-warriors.austriaeast.cloudapp.azure.com](https://esprit-events-warriors.austriaeast.cloudapp.azure.com).
2. **Authentification Keycloak :** cliquer sur **Créer un compte** ou **Se connecter** → redirection vers le portail Keycloak personnalisé (`esprit-campus`) → retour automatique dans l'application avec le profil et les rôles associés.
3. **Vérification de la sécurité Gateway :** un appel direct sans jeton sur `/api-gw/events` renvoie `401 Unauthorized` ; une fois connecté, le front injecte automatiquement `Authorization: Bearer <token>`.
4. **Parcours fonctionnels et inter-services (données pré-initialisées) :**
   * **Synchrone (*Événements ↔ Planning*) :** créer un événement de type `HACKATHON` en sélectionnant une salle du Planning puis cliquer sur **Publier** (contrôle de disponibilité en temps réel).
   * **Asynchrone (*Événements → Compétitions → Fidélité*) :** vérifier l'apparition automatique du Hackathon dans *Compétitions & Équipes*, évaluer un projet soumis et clôturer le podium.
   * **Asynchrone (*Sponsors → Logistique*) :** accepter une convention partenaire en attente dans *Partenaires & Sponsors* et constater l'attribution automatique d'un stand dans *Logistique & Stands*.
   * **Asynchrone (*Feedback → Fidélité*) :** déposer un avis dans *Intervenants & Avis* et vérifier le crédit automatique de points (et le blocage anti-doublon `409`).

### B. Tester en local avec Docker Compose
1. Compiler les archives `.jar` des microservices Java via Maven (`clean package -DskipTests`).
2. Lancer l'ensemble de la stack depuis la racine du dépôt :
   ```powershell
   docker compose up -d --build
   ```
3. Vérifier l'état de la plateforme :
   * **Eureka :** vérifier que l'API Gateway et les 7 microservices apparaissent `UP`.
   * **Config Server :** consulter `/application/default` et les logs de démarrage (`Located environment`).
   * **Swagger unifié :** ouvrir `/swagger-ui.html` sur l'API Gateway pour tester l'ensemble des 7 APIs.
   * **Bases isolées :** consulter les bases PostgreSQL séparées via l'interface web **Adminer**.
   * **Application Front-end :** se connecter via Keycloak et parcourir l'ensemble des modules.

---

## 7. Structure du Dépôt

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
│   ├── caddy/                # Reverse-proxy HTTPS automatique (Let's Encrypt) pour le Cloud
│   ├── keycloak/             # Realm OIDC (events-realm.json) et thème personnalisé esprit-campus
│   ├── mysql/                # Script d'initialisation des bases MySQL
│   └── postgres/             # Script d'initialisation des bases PostgreSQL
├── Documentation/
│   ├── Diagrams/             # Diagrammes UML et architecture globale
│   └── Presentation/         # Supports de présentation et dossier technique
├── Frontend/                 # Application front-end React (Vite + Tailwind CSS + Keycloak)
├── docker-compose.yml        # Orchestration locale complète
├── docker-compose.cloud.yml  # Orchestration Cloud (Microsoft Azure + Docker Hub + HTTPS)
└── README.md                 # Documentation globale du projet
```

---

## 8. Diagrammes du Projet

Tous les diagrammes de conception et d'architecture sont disponibles dans [`Documentation/Diagrams/`](Documentation/Diagrams) :

* [Architecture Technique](Documentation/Diagrams/architecture-technique.png) — *Vue globale des composants (Gateway, Eureka, Keycloak, RabbitMQ et microservices)*
* [Diagramme de Classes Global](Documentation/Diagrams/class-diagram.png) — *Modèle conceptuel métier des entités et relations*
* [Diagramme de Cas d'Utilisation](Documentation/Diagrams/Use_Case.png) — *Acteurs et fonctionnalités principales de la plateforme*
* [Communications Synchrones](Documentation/Diagrams/communications-synchrones.png) — *Appels REST inter-services via OpenFeign*
* [Communications Asynchrones](Documentation/Diagrams/communications-asynchrones.png) — *Flux événementiels publiés et consommés via RabbitMQ*

---

## 9. Organisation Git de l'Équipe

* Chaque membre développe son microservice sur sa propre branche dédiée avant fusion par Pull Request vers `main`.
* La documentation spécifique à chaque service (endpoints, entités, sécurité, lancement local et Docker) est maintenue dans `Backend/<nom-du-service>/README.md`.
