# Infrastructure Docker & Initialisation (`docker/`)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Rôle :** Scripts d'initialisation automatique des bases de données et configuration du realm Keycloak montés par le fichier racine [`docker-compose.yml`](../docker-compose.yml).

---

## Contenu du Dossier

| Chemin | Rôle |
| :--- | :--- |
| [`postgres/init-databases.sql`](postgres/init-databases.sql) | Crée automatiquement au premier démarrage du conteneur PostgreSQL les bases isolées (`competitions_db`, `feedback_db`, `planning_db`, `logistique_db`). |
| [`mysql/init-databases.sql`](mysql/init-databases.sql) | Crée automatiquement au premier démarrage du conteneur MySQL les bases isolées (`evenements_db`, `sponsors_db`). |
| [`keycloak/events-realm.json`](keycloak/events-realm.json) | Définit la structure du realm **`events`** (client `api-gateway`, protocoles OIDC) importée automatiquement au démarrage de Keycloak (`--import-realm`). |

> **Persistance :** Les données PostgreSQL, MySQL, MongoDB et Keycloak sont conservées dans des volumes Docker nommés (`postgres_data`, `mysql_data`, `mongo_data`, `keycloak_data`).

---

## Commandes Utiles (depuis la racine du dépôt)

```powershell
# Démarrer toute la stack (reconstruire les images des microservices si nécessaire)
docker compose up -d --build

# Reconstruire et redémarrer un seul microservice après modification du code et du .jar
docker compose up -d --build <nom-du-service>

# Consulter l'état et les logs des conteneurs
docker compose ps
docker compose logs -f <nom-du-service>

# Arrêter la stack (en conservant les données des volumes)
docker compose down
```

---

## Ajouter un Microservice à `docker-compose.yml`

1. Créer un `Dockerfile` dans `Backend/<service>/` (format cours : `FROM eclipse-temurin:17`, `EXPOSE`, `ADD target/<artifactId>-0.0.1-SNAPSHOT.jar`, `ENTRYPOINT`).
2. Générer le `.jar` via Maven (`clean` puis `install`).
3. Décommenter et adapter le bloc du service dans [`docker-compose.yml`](../docker-compose.yml), puis lancer `docker compose up -d --build <nom-du-service>`.
