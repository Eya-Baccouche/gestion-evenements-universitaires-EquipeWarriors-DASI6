# Microservice Planning des salles (backend)

Spring Boot 3.2.5 / Java 17 / PostgreSQL — équipe Warriors. Port **8082**, nom Eureka `planning-service`.

## Lancer
1. Créer la base : `CREATE DATABASE planning_db;`
2. Vérifier `application.yml` (utilisateur/mot de passe PostgreSQL).
3. Démarrer Eureka (8761), puis `mvn spring-boot:run`.

`schema.sql` et `data.sql` sont exécutés à chaque démarrage : ils sont **rejouables** (ON CONFLICT / NOT EXISTS).
Remplacez votre ancien `data.sql` par celui-ci : l'erreur `uk_batiment_nom` venait d'un INSERT non rejouable.

## Rôles (en-têtes, posés par la Gateway à partir du JWT Keycloak)
- `X-User-Id` : identifiant du demandeur
- `X-User-Role` : `ADMIN` ou `ORGANISATEUR` (défaut)

Route Gateway : `Path=/api/planning/**` → `lb://planning-service`.

## Endpoints (/api/planning)
| Ressource | Endpoints |
|---|---|
| batiments | GET, GET/{id}, POST, PUT/{id}, DELETE/{id} (écriture ADMIN) |
| salles | GET (type, statut, batimentId), GET /disponibles, GET/{id}, GET/{id}/planning, POST, PUT, PATCH/{id}/statut, DELETE (écriture ADMIN) |
| tables | GET (salleId), GET/{id}, POST, PUT, DELETE (écriture ADMIN) |
| reservations | GET (ADMIN, filtres), GET /mes-reservations, GET/{id}, POST, PUT/{id}, PATCH /{id}/annuler, /valider (ADMIN), /refuser (ADMIN) |
| statistiques | GET /occupation (ADMIN) |

## Règles
R-S1 pas de chevauchement (service + contrainte GiST) · R-S2 fin > début · R-S4 capacité · R-S5 salle DISPONIBLE ·
R-A1..A7 admin · R-O1..O6 organisateur.

## Exemples
```
curl -H "X-User-Id: org1" "http://localhost:8082/api/planning/salles/disponibles?date=2026-12-20&heureDebut=09:00&heureFin=11:00&capaciteMin=30"
curl -X POST -H "Content-Type: application/json" -H "X-User-Id: org1" http://localhost:8082/api/planning/reservations \
 -d '{"salleId":3,"titre":"Cours","dateReservation":"2026-12-20","heureDebut":"09:00","heureFin":"11:00","nombrePersonnes":30}'
curl -X PATCH -H "X-User-Role: ADMIN" http://localhost:8082/api/planning/reservations/2/valider
```

## Securité Keycloak (ateliers Keycloak Gateway + sécurisation d'un MS)
`planning.security.enabled` dans `application.yml` :
- `false` (défaut) : tout est ouvert, le rôle vient des en-têtes `X-User-Id` / `X-User-Role`.
- `true` : un jeton JWT Keycloak est obligatoire (401 sinon). L'utilisateur (`preferred_username`) et le rôle
  (Keycloak `admin` -> ADMIN, `user` -> ORGANISATEUR) viennent du jeton ; les en-têtes envoyés par le client sont ignorés.
Toujours accessibles sans jeton : `/actuator/**`, Swagger, et `/api/salles/{id}/disponibilite` (appel OpenFeign inter-services).
Le dossier `gateway-keycloak/` contient la configuration à ajouter dans la Gateway.
