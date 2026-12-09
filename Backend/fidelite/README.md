# Microservice Fidelite et recompenses (Hana Abidi) - port 8086

Spring Boot 3.2 / Java 17 / Maven / MongoDB / RabbitMQ / Keycloak / Eureka / Swagger.
Dossier `Backend/fidelite`, branche `feature/fidelite`.
Points d'engagement, niveaux Bronze/Silver/Gold, catalogue de recompenses (sweats, goodies, bons de certification).

## Types des identifiants (alignes sur les autres microservices)
| Champ | Type | Remarque |
|---|---|---|
| `participantId` (= `userId` de competitionEquipe, `participantId` de feedback) | **Long** | _id du compte |
| `evenementId` | **Long** | comme evenements / feedback / competitions |
| `Recompense.id`, `Mouvement.id` | **Long** | auto-increment via la collection `compteurs` (MongoDB n'a pas d'ID Long natif) |
| `Mouvement.cle` | String | cle anti-doublon unique `participantId_evenementId_ACTION` |
| `Mouvement.adminSub` | String | `sub` Keycloak (UUID) de l'admin qui a fait l'ajustement (audit) |

> **Base MongoDB** : si tu as deja lance une ancienne version (ids String), **supprime la base `fidelite`** dans Compass avant de relancer.

## Lancer (IntelliJ)
1. MongoDB sur `localhost:27017`.
2. `File > Open` : `pom.xml`, JDK 17, Lombok active.
3. Lancer `FideliteApplication` (profil `dev` par defaut).
4. Swagger : http://localhost:8086/swagger-ui.html

### Profil dev (par defaut en local)
- Pas de Keycloak : toutes les requetes sont executees comme l'utilisateur **123** (roles ADMIN, ORGANISATEUR, PARTICIPANT).
- Donnees de demo : 123 = 140 pts BRONZE, 124 (Ali) = 240 pts SILVER, 125 (Sarra) = 510 pts GOLD.
- Postman : en-tetes `X-User-Id` (nombre) et `X-Roles` pour changer d'utilisateur.
- Eureka et RabbitMQ sont coupes par defaut : `EUREKA_ENABLED=true`, `RABBIT_LISTENER_ENABLED=true` pour les activer.
- **Production / Docker** : `SPRING_PROFILES_ACTIVE=prod` (securite Keycloak active).

## Bareme (modifiable dans application.yml)
| Action | Points | Evenement RabbitMQ | Emetteur |
|---|---|---|---|
| PARTICIPATION | +50 | `presence.enregistree` (exchange `evenements`) | **a confirmer avec Evenements / Check-in** |
| AVIS depose | +20 | `avis.depose` (exchange `feedback.exchange`) ou `avis.envoye` (exchange `evenements`) | Feedback |
| VICTOIRE_HACKATHON | +300 | `competition.gagnee` (exchange `evenements`) | Competitions et equipes |
| ECHANGE | - cout | API `POST /rewards/{id}/redeem` | - |
| AJUSTEMENT_ADMIN | +/- n | API `POST /loyalty/accounts/{id}/adjustments` | Admin |

Niveaux : BRONZE 0-199, SILVER 200-499, GOLD 500 et plus.

## Endpoints
| Methode | URL | Acces | Codes |
|---|---|---|---|
| GET | /loyalty/me | Participant | 200 |
| GET | /loyalty/me/movements | Participant | 200 |
| GET | /loyalty/leaderboard?limit= | Authentifie | 200 |
| GET | /loyalty/accounts?page=&size= | Admin, Organisateur | 200 |
| GET | /loyalty/accounts/{participantId} | Admin, Organisateur | 200, 400, 404 |
| GET | /loyalty/accounts/{participantId}/movements | Admin, Organisateur | 200, 404 |
| POST | /loyalty/accounts/{participantId}/adjustments | Admin | 200, 400, 403, 404, 409 |
| DELETE | /loyalty/accounts/{participantId} | Admin | 204, 403, 404 |
| GET | /rewards?categorie= | Authentifie | 200 |
| GET | /rewards/{id} | Authentifie | 200, 404 |
| POST | /rewards | Admin | 201, 400, 403 |
| PUT | /rewards/{id} | Admin | 200, 404 |
| DELETE | /rewards/{id} | Admin | 204, 403, 404 |
| POST | /rewards/{id}/redeem | Participant | 200, 404, 409 |

Un id qui n'est pas un nombre (`/rewards/abc`) renvoie 400.

## Ajustement manuel (Admin)
`POST /loyalty/accounts/124/adjustments`
```json
{ "points": 100, "motif": "Bonus benevole atelier" }
```
- `points` > 0 : ajout (le compte est cree s'il n'existe pas) ; < 0 : retrait.
- 400 si `points` = 0 ou `motif` vide ; 404 si retrait sur un compte inexistant ; 409 si le solde deviendrait negatif.
- Un mouvement `AJUSTEMENT_ADMIN` (avec `motif` et `adminSub`) est ajoute a l'historique.
- Supprimer un compte supprime aussi son historique (les anti-doublons correspondants disparaissent).

## Test dans Swagger (profil dev)
1. `GET /loyalty/me` -> 140 points, BRONZE (user 123)
2. `GET /loyalty/leaderboard` -> 125 (GOLD), 124 (SILVER), 123 (BRONZE)
3. `GET /rewards` -> ids 1, 2, 3 ; `GET /rewards?categorie=SWEAT`
4. `POST /rewards/1/redeem` (goodies, 80 pts) -> 200, solde 60 ; `POST /rewards/2/redeem` (sweat, 300) -> 409
5. `POST /rewards` : `{ "nom": "Mug", "categorie": "GOODIES", "coutPoints": 30, "stock": 10 }` -> 201 ; `coutPoints: 0` -> 400
6. `PUT /rewards/4`, `GET /rewards/4`, `DELETE /rewards/4` -> 200 / 200 / 204 ; puis `GET /rewards/4` -> 404
7. `POST /loyalty/accounts/124/adjustments` `{ "points": -1000, "motif": "test" }` -> 409 ; `{ "points": 50, "motif": "bonus" }` -> 200
8. `GET /loyalty/accounts`, `GET /loyalty/accounts/124/movements`, `DELETE /loyalty/accounts/999` -> 404

## Test RabbitMQ (communication asynchrone)
1. `docker compose up -d rabbitmq` puis relancer fidelite avec `RABBIT_LISTENER_ENABLED=true`.
2. **Vrai flux** : cloturer une competition dans competitionEquipe
   (`PUT .../Competitions&Equipes/...` cloture) -> `competition.gagnee` -> +300 a chaque membre de l'equipe gagnante.
   Deposer un avis dans feedback (`POST /events/{id}/feedback`) -> `avis.depose` -> +20.
3. **A la main** : http://localhost:15672 (guest/guest) > Exchanges > `evenements` (ou `feedback.exchange`) > Publish :

| Exchange | Routing key | Payload | Effet |
|---|---|---|---|
| evenements | `presence.enregistree` | `{"evenementId":7,"participantId":123}` | +50 |
| feedback.exchange | `avis.depose` | `{"avisId":1,"evenementId":7,"participantId":123,"note":5}` | +20 |
| evenements | `competition.gagnee` | `{"evenementId":10,"participantIds":[123,124]}` | +300 chacun |

Le meme message envoye 2 fois n'ajoute les points qu'une seule fois. Une liste `participantIds` vide est ignoree sans erreur.

## Keycloak (profil prod) : l'id Long dans le jeton
Le `sub` de Keycloak est un UUID, mais les services metier utilisent des ids **Long**. Fidelite lit l'id Long dans un claim `user_id` :
1. Keycloak (realm `events`, http://localhost:9090) > Realm settings > General > **Unmanaged attributes = Enabled**.
2. Users > l'utilisateur > Attributes : `user_id` = `123` (le meme id que `userId` dans competitionEquipe).
3. Clients > (le client utilise par le front) > Client scopes > `<client>-dedicated` > Add mapper > **User Attribute** :
   User Attribute `user_id`, Token Claim Name `user_id`, Claim JSON Type **long**, Add to access token ON.
4. Roles realm `ADMIN`, `ORGANISATEUR`, `PARTICIPANT` assignes aux utilisateurs.
Le nom du claim se change avec `fidelite.security.user-id-claim`. Sans ce claim, `/loyalty/me` et `redeem` repondent 400 ;
les endpoints admin (`/loyalty/accounts/{id}`) marchent sans.

## Eureka + API Gateway (deja dans `main`, a ne pas modifier)
- Fidelite s'enregistre dans Eureka sous le nom `fidelite` (`spring.application.name`, client Eureka sur http://localhost:8761/eureka).
- La gateway (port 8090) a `discovery.locator.enabled=true` + `lower-case-service-id=true` : **aucune route a ajouter**.
  Fidelite est joignable via `http://localhost:8090/fidelite/loyalty/me` et `http://localhost:8090/fidelite/rewards`
  (la gateway enleve le prefixe `/fidelite`). La gateway exige un jeton Keycloak (realm `events`, issuer http://localhost:9090/realms/events) et le transmet a fidelite.
- Ordre de demarrage : Keycloak, Eureka, RabbitMQ + MongoDB, fidelite (`SPRING_PROFILES_ACTIVE=prod`), puis api-gateway.
- Swagger : directement sur http://localhost:8086/swagger-ui.html (bouton Authorize, coller le token).

## Base MongoDB `fidelite`
| Collection | Contenu |
|---|---|
| `comptes` | `_id` = participantId (Long), points, niveau |
| `mouvements` | id (Long), participantId, evenementId, action, points, date, cle (unique), motif, adminSub |
| `recompenses` | id (Long), nom, categorie, partenaire, coutPoints, stock (3 recompenses au demarrage) |
| `compteurs` | sequences auto-increment (`recompenses`, `mouvements`) |

## Regles
- Anti-doublon : index unique sur `mouvements.cle` (`participantId_evenementId_ACTION`).
- Echange : stock decremente puis points debites de facon atomique ; 409 si stock epuise ou points insuffisants.
- Fidelite est uniquement consumer (file `fidelite.queue`) ; aucun appel synchrone vers les autres services.
- Pas de vrai mot de passe dans le depot (guest/guest local uniquement).
