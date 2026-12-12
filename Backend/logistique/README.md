# Service Logistique & Équipements

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Responsable :** Service Commun (Équipe Warriors)
- **Technologies :** Python (FastAPI), SQLAlchemy, Pydantic v2, PostgreSQL, Pika (RabbitMQ), HTTPX (Eureka & communication synchrone), Pytest.
- **Rôle :** Microservice polyglotte dédié à la gestion de l'inventaire matériel partagé (kits IoT, micros, vidéoprojecteurs, matériel réseau), aux demandes d'emprunt/restitution et à l'affectation des stands sponsors.

---

## Fonctionnalités Clés

1. **Gestion de l'Inventaire Matériel (`/api/logistique/equipements`) :**
   - CRUD complet des équipements avec catégories (`AUDIOVISUEL`, `IOT_ROBOTIQUE`, `INFORMATIQUE`, `MOBILIER`, `RESEAU`, `AUTRE`).
   - Suivi temps réel du stock total (`quantiteStock`) et du stock disponible (`quantiteDisponible`).
   - Protection contre les doublons (`409 Conflict`) et contre la suppression d'un équipement ayant des emprunts actifs.

2. **Demandes d'Emprunt & Restitutions (`/api/logistique/emprunts`) :**
   - Contrôle automatique du stock disponible lors d'un emprunt et décrémentation transactionnelle.
   - Validation synchrone de l'événement parent auprès de **`evenements-service`** (`GET /api/evenements/{evenementId}`) avec découverte dynamique via Eureka.
   - Restitution idempotente (`PUT /api/logistique/emprunts/{id}/restituer`) avec état du matériel (`BON_ETAT`, `ENDOMMAGE`, `MANQUANT`), réintégration automatique du stock et diffusion d'un événement RabbitMQ.

3. **Gestion des Stands Sponsors (`/api/logistique/stands`) :**
   - CRUD complet des stands (code unique, zone, surface, matériel inclus).
   - Affectation à un événement / sponsor (`PUT /api/logistique/stands/{id}/affecter`) et libération (`PUT /api/logistique/stands/{id}/liberer`).

---

## Communications Inter-Microservices

### Synchrone (HTTP / REST via Eureka)
- **`logistique` → `evenements-service` :** vérification de l'existence de l'événement cible via `GET /api/evenements/{evenementId}` avant la création d'un emprunt ou l'affectation d'un stand.

### Asynchrone (RabbitMQ — TopicExchange `evenements.topic`)
- **Producteur :**
  - `materiel.restitue` → publié lors de chaque restitution de matériel avec le payload `{ evenementId, equipementId, etat, dateRestitution }` ; consommé simultanément par **`evenements-service`** (`MaterielRestitueConsumer`) et **`sponsors`** (`MaterielRestitueListener`).
- **Consommateurs :**
  - `convention.validee` (file `logistique.convention.validee.queue`) → réserve automatiquement et de façon idempotente un stand disponible lorsqu'une convention sponsor inclut un stand (`standInclus = true`).
  - `evenement.cree` (file `logistique.evenement.cree.queue`) → génère des pré-réservations `EN_ATTENTE` pour les matériels demandés (`materielsDemandes`).
  - `evenement.annule` (file `logistique.evenement.annule.queue`) → annule les emprunts actifs, restaure les stocks et libère les stands associés à l'événement annulé.

---

## Configuration & Lancement Local

### Variables d'environnement principales
- Base de données : `DB_HOST`, `DB_PORT`, `DB_NAME` (`logistique_db`), `DB_USER`, `DB_PASSWORD` (ou `DATABASE_URL`).
- Découverte Eureka : `EUREKA_ENABLED`, `EUREKA_HOST`, `EUREKA_PORT`, `EUREKA_INSTANCE_IP_ADDRESS`.
- RabbitMQ : `RABBITMQ_ENABLED`, `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASS`, `RABBITMQ_EXCHANGE`.
- Validation synchrone Événements : `EVENEMENTS_SERVICE_NAME`, `EVENEMENTS_SERVICE_URL`, `VALIDATE_EVENEMENT_STRICT`.

### Installation et démarrage
```powershell
cd Backend/logistique
python -m venv .venv
.\.venv\Scripts\pip install -r requirements.txt
.\.venv\Scripts\python -m uvicorn app.main:app --host 0.0.0.0 --port <SERVER_PORT> --reload
```

### Tests automatisés
```powershell
cd Backend/logistique
.\.venv\Scripts\pytest -v
```

### Documentation OpenAPI / Swagger
- Documentation locale FastAPI : `/docs` et `/openapi.json`.
- Portail Swagger unifié via l'API Gateway : `/swagger-ui.html` (sélectionner **`Logistique & Stands`**).
