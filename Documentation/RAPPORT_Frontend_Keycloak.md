# Rapport : frontend + Keycloak + Docker (branche `frontend-equipe`)

Auteur des corrections : Youssef Saibi (Feedback). Frontend d'origine : Eya Baccouche.

## 1. Objectif

Valider le schéma demandé par le professeur : frontend -> API Gateway -> microservices, avec Keycloak (authentification), Eureka (annuaire), le tout lancé par un seul `docker compose`.

## 2. Ce qui a été testé

| Test | Résultat |
|---|---|
| Le frontend utilise Keycloak (`keycloak-js`, client `frontend`, PKCE S256) | Oui |
| Clic « Se connecter » -> page Keycloak -> retour sur le site | OK |
| Token envoyé à la Gateway (`Authorization: Bearer`) | OK (code + test en conteneurs) |
| Page affichée après connexion | **Était vide** (voir 3.1), corrigé |
| `docker compose up --build` complet (12 conteneurs) | OK après compilation des jars |
| Gateway sans token / avec token (sponsors, packs, conventions, logistique, loyalty, rewards) | 401 / 200 |
| Token du Keycloak Docker : `user_id` et rôles `PARTICIPANT`, `ETUDIANT` | OK |

## 3. Corrections faites (commits `44e7fd7`, `abb5d03`)

1. `Frontend/src/modules/dashboard/DashboardPage.jsx` : imports manquants (`useAuth`, `Link`, icônes lucide `ArrowUpRight, Award, Building2, CalendarDays, Handshake, MapPin, Package, Sparkles, Trophy, Users`). La page plantait (écran vide) après la connexion.
2. `docker-compose.yml` : ajout du service `frontend` (Nginx, port 3000), qui démarre après la Gateway et Keycloak.
3. `docker/keycloak/events-realm.json` : ajout des rôles `ADMIN` et `PARTICIPANT` (attendus par les microservices) et du rôle `PARTICIPANT` dans le rôle par défaut ; ajout du mapper `user_id` (attribut utilisateur, type long) sur le client `frontend`.

## 4. Limites à corriger

| # | Limite | Responsable conseillé | Solution proposée |
|---|---|---|---|
| 1 | `user_id` non automatique : seul un administrateur peut l'ajouter à un utilisateur. Un étudiant qui s'inscrit seul n'en a pas, et Feedback refuse son avis (message clair). | Eya Baccouche + Youssef | Décider d'une source d'identifiant numérique (service qui l'attribue, ou accepter l'identifiant Keycloak texte côté microservices). |
| 2 | Le rôle par défaut du realm importé ne contient pas `ETUDIANT`/`PARTICIPANT` (le composite n'est pas pris à l'import) : un nouvel inscrit n'a pas ces rôles. | Eya Baccouche | Déclarer le rôle `default-roles-events` avec ses composites dans `roles.realm`, ou affecter un groupe par défaut. |
| 3 | Dockerfiles style TP (`ADD target/*.jar`) : `docker compose up --build` échoue si les jars n'existent pas. | Chaque propriétaire de service | Lancer `mvn clean install` avant, le documenter dans le README, ou passer en multistage. |
| 4 | ~~Feedback absent du compose~~ **Ajouté** (section 7). Planning et Événements restent absents. | Amal (Planning, aussi sans Dockerfile), Eya Ben Saber (Événements) | Ajouter leur bloc au compose. |
| 5 | ~~Pas de Config Server~~ **Ajouté** (voir section 6). Reste : Feedback l'utilise déjà dans son code mais n'est pas dans le compose ; Logistique (Python) ne l'utilise pas ; Planning et Événements non branchés. | Équipe | Brancher les services restants (dépendance `spring-cloud-starter-config` + `spring.config.import=optional:configserver:...`). |
| 6 | Deux realms Keycloak différents (`docker/keycloak/events-realm.json` et `Backend/keycloak/realm-events.json`, clients `frontend` vs `events-app`, rôles différents). | Équipe | Garder un seul realm de référence. |
| 7 | Mot de passe de base de Feedback par défaut (`youssef10`) dans `application.properties`, donc dans le jar de l'image Docker Hub publique. | Youssef | Retirer la valeur par défaut, passer par variable d'environnement. |
| 8 | ~~Feedback non testé~~ **Testé** via la Gateway, y compris le lien RabbitMQ vers Fidélité (section 7). | - | - |

## 5. Reproduire le test

1. `mvn clean install` (en sautant les tests) dans `Backend/eureka-server`, `api-gateway`, `competitionEquipe`, `sponsors`, `fidelite`.
2. `docker compose up -d --build` à la racine.
3. Ouvrir http://localhost:3000 (frontend) et http://localhost:9090 (Keycloak, admin/admin).
4. Créer un utilisateur dans le realm `events`, lui donner `ETUDIANT`/`PARTICIPANT` et l'attribut `user_id`.

## 6. Config Server (ajouté ensuite)

- Nouveau service `Backend/config-server` (Spring Cloud Config, port 8888, mode `native`) : il sert les fichiers de `src/main/resources/config/`. Fichier commun `application.yml` : adresse d'Eureka (`http://eureka-server:8761/eureka/`) et marqueur `config.source`.
- Branché sur l'API Gateway, Compétitions, Sponsors et Fidélité, avec `spring.config.import=optional:configserver:...` : un service démarre même si le Config Server est absent.
- Ajouté au `docker-compose.yml` (`config-server`, avec `depends_on` des 4 services).
- Test : les 4 services journalisent `Located environment`, Eureka les voit tous `UP`, la Gateway répond toujours 401 sans token et 200 avec.
- Erreur rencontrée puis corrigée : l'adresse d'Eureka servie avec un `\` devant (échappement) cassait l'enregistrement, et le Config Server ne résout pas ses propres variables d'environnement ; l'adresse du compose est donc écrite en dur dans son fichier.
- Limite : la valeur en dur ne vaut que pour le réseau Docker. Hors Docker, le Config Server est absent et chaque service garde sa propre configuration. Les services démarrés avant le Config Server continuent sans lui : redémarrer (ou ajouter un `healthcheck` + `depends_on: condition: service_healthy`).

## 7. Feedback dans le compose (ajouté ensuite)

- Service `feedback` : image `youssefsaibi/feedback:v2.0` (Docker Hub), port 8084, profil `prod` (Keycloak), base `feedbackdb` dans `postgres-db`, RabbitMQ, Eureka, Config Server.
- Test via la Gateway avec de vrais tokens : sans token 401 ; participant lit 200 ; participant crée un intervenant 403 ; organisateur crée un intervenant 201 ; organisateur dépose un avis 403 ; participant dépose un avis 201.
- Feedback reçoit bien sa configuration du Config Server (`Located environment: name=feedback`).
- Correction d'ordre de démarrage : `healthcheck` sur `config-server` et `depends_on: condition: service_healthy` pour les 5 services qui l'utilisent. Avant, Feedback démarrait trop tôt et continuait sans configuration.
- **Lien RabbitMQ Feedback -> Fidélité vérifié** (en lisant le compte avec `GET /loyalty/accounts/7`, réservé ADMIN/ORGANISATEUR, donc sans dépendre du profil `dev` de Fidélité) : avant 20 points ; un avis du participant 7 renvoie 201 ; Fidélité journalise `Evenement recu : avis.envoye` ; après 40 points avec un mouvement `AVIS +20` ; un 2e avis identique renvoie 409 et les points restent à 40.
- Limite restante : l'événement de l'avis n'est pas contrôlé (Événements absent du compose) : un avis est accepté pour n'importe quel numéro d'événement.
