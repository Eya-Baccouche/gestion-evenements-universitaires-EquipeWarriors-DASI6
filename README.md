# Gestion des Événements Universitaires

> **Module :** Architecture Web Distribuée (AWD) — ESPRIT 4DAS6 (2026-2027)  
> **Équipe :** **Warriors** — Eya Baccouche · Rayen Amri · Youssef Saibi · Eya Ben Saber · Hana Abidi · Amal Barhoumi

---

## 1. Présentation du Projet

**Gestion des Événements Universitaires** est une plateforme web distribuée dédiée au pilotage complet du cycle de vie des événements académiques et parascolaires (conférences, hackathons, compétitions, ateliers et forums partenaires).

La plateforme couvre les besoins de l'ensemble des acteurs du campus (**Étudiants / Participants**, **Organisateurs / Administrateurs**, **Intervenants / Jurys** et **Sponsors / Partenaires**) :
* Création, publication et suivi des jauges d'inscription aux événements.
* Organisation de compétitions et hackathons, formation d'équipes (*Smart Matching* multi-rôles), soumission de projets et évaluation pondérée par les jurys.
* Planification des salles et détection des conflits horaires.
* Gestion des packs de sponsoring, conventions et suivi des partenaires.
* Affectation des intervenants/jurys et collecte des avis de satisfaction.
* Programme de fidélité et gamification (points d'engagement, classements et récompenses).
* Gestion partagée de la logistique matérielle et des stands.

---

## 2. Architecture & Découpage en 7 Microservices

Le système repose sur une architecture microservices appliquant le pattern ***Database-per-Service*** avec une **persistance polyglotte** (MySQL, PostgreSQL, MongoDB) :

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

## 3. Socle Commun d'Infrastructure & Sécurité

L'écosystème technique repose sur **Spring Cloud**, **Keycloak** et **RabbitMQ** :

* **Service Registry ([`Backend/eureka-server`](Backend/eureka-server)) :** Netflix Eureka Server assurant l'enregistrement et la découverte dynamique des microservices.
* **API Gateway ([`Backend/api-gateway`](Backend/api-gateway)) :** Spring Cloud Gateway servant de point d'entrée unique, avec routage dynamique via Eureka et sécurisation centralisée en **OAuth2 Resource Server (JWT)**.
* **Sécurité & IAM (Keycloak) :** Authentification OAuth2 / OpenID Connect, gestion des tokens JWT et contrôle d'accès par rôles (RBAC).
* **Config Server ([`Backend/config-server`](Backend/config-server)) :** Spring Cloud Config Server pour la centralisation des configurations applicatives.
* **Message Broker (RabbitMQ) :** Bus d'événements AMQP pour le découplage asynchrone entre microservices.
* **Front-end :** Application web unique développée avec **React (Vite)** consommant l'API Gateway.
* **Conteneurisation :** Docker & Docker Compose pour l'orchestration complète de la plateforme.

---

## 4. Communications Inter-Microservices

Les échanges entre les services combinent deux modes complémentaires :

* **Communications Synchrones (Spring Cloud OpenFeign + Eureka) :** utilisées pour les validations bloquantes et la récupération de données temps réel (ex. vérification de l'existence d'un événement parent lors de la création d'une compétition ou du dépôt d'un avis, contrôle des salles et disponibilités).
* **Communications Asynchrones (RabbitMQ — Topic Exchange) :** utilisées pour propager les événements métier sans couplage ni blocage (ex. clôture d'une compétition et attribution automatique de points de victoire dans *Fidélité*, dépôt d'avis, confirmation de participation).

---

## 5. Structure du Dépôt

```text
gestion-evenements-universitaires/
├── Backend/
│   ├── eureka-server/        # Serveur de découverte Netflix Eureka
│   ├── api-gateway/          # Passerelle Spring Cloud Gateway + sécurité Keycloak JWT
│   ├── config-server/        # Serveur de configuration centralisée
│   ├── evenements/           # Microservice Événements (MySQL)
│   ├── competitionEquipe/    # Microservice Compétitions & Équipes (PostgreSQL)
│   ├── sponsors/             # Microservice Sponsors & Partenariats (MySQL)
│   ├── feedback/             # Microservice Feedback & Intervenants (PostgreSQL)
│   ├── fidelite/             # Microservice Fidélité & Récompenses (MongoDB)
│   ├── planning/             # Microservice Planning des Salles (PostgreSQL)
│   └── logistique/           # Microservice Logistique & Équipements (FastAPI)
├── Documentation/
│   └── Diagrams/             # Diagrammes UML et architecture globale
└── README.md                 # Documentation globale du projet
```

---

## 6. Diagrammes du Projet

Tous les diagrammes de conception et d'architecture sont disponibles dans [`Documentation/Diagrams/`](Documentation/Diagrams) :

* [Architecture Technique](Documentation/Diagrams/architecture-technique.png) — *Vue globale des composants (Gateway, Eureka, Keycloak, RabbitMQ et microservices)*
* [Diagramme de Classes Global](Documentation/Diagrams/class-diagram.png) — *Modèle conceptuel métier des entités et relations*
* [Diagramme de Cas d'Utilisation](Documentation/Diagrams/Use_Case.png) — *Acteurs et fonctionnalités principales de la plateforme*
* [Communications Synchrones](Documentation/Diagrams/communications-synchrones.png) — *Appels REST inter-services via OpenFeign*
* [Communications Asynchrones](Documentation/Diagrams/communications-asynchrones.png) — *Flux événementiels publiés et consommés via RabbitMQ*

---

## 7. Organisation Git de l'Équipe

* Chaque membre développe son microservice sur sa propre branche dédiée avant fusion par Pull Request vers `main`.
* La documentation spécifique à chaque service (endpoints, entités, lancement local) est maintenue dans `Backend/<nom-du-service>/README.md` afin de conserver ce `README.md` racine propre et global.
