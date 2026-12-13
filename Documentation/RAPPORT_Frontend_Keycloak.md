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
| 4 | Feedback, Planning et Événements absents du compose racine : leurs routes ne sont pas testables de bout en bout depuis ce frontend. | Youssef (Feedback), Amal (Planning, aussi sans Dockerfile), Eya Ben Saber (Événements) | Ajouter leur bloc au compose (Feedback : image `youssefsaibi/feedback:v2.0`, profil `prod`). |
| 5 | Pas de Config Server (présent sur le schéma du professeur). | Équipe | À confirmer avec le professeur si obligatoire. |
| 6 | Deux realms Keycloak différents (`docker/keycloak/events-realm.json` et `Backend/keycloak/realm-events.json`, clients `frontend` vs `events-app`, rôles différents). | Équipe | Garder un seul realm de référence. |
| 7 | Mot de passe de base de Feedback par défaut (`youssef10`) dans `application.properties`, donc dans le jar de l'image Docker Hub publique. | Youssef | Retirer la valeur par défaut, passer par variable d'environnement. |
| 8 | Connexion non testée de bout en bout pour Feedback depuis ce frontend. | Youssef | Tester après ajout au compose (limite 4). |

## 5. Reproduire le test

1. `mvn clean install` (en sautant les tests) dans `Backend/eureka-server`, `api-gateway`, `competitionEquipe`, `sponsors`, `fidelite`.
2. `docker compose up -d --build` à la racine.
3. Ouvrir http://localhost:3000 (frontend) et http://localhost:9090 (Keycloak, admin/admin).
4. Créer un utilisateur dans le realm `events`, lui donner `ETUDIANT`/`PARTICIPANT` et l'attribut `user_id`.
