# Keycloak - realm `events` (commun a l'equipe)

Base : `realm-export.json` d'Eya Baccouche (client `api-gateway`), complete avec les roles et des utilisateurs de test.
**Valeurs de TEST uniquement (developpement local). Ne jamais utiliser en production.**

## Contenu de `realm-events.json`
- Roles : `ADMIN`, `ORGANISATEUR`, `PARTICIPANT`
- Client `api-gateway` (secret genere par Keycloak a l'import : le regenerer dans Clients > api-gateway > Credentials)
- Client `events-app` (Direct Access Grants) : sert a obtenir un token avec un nom d'utilisateur et un mot de passe. Il ajoute le claim `user_id` (nombre) au token.
- Utilisateurs de test :

| Utilisateur | Role | user_id | Mot de passe |
|---|---|---|---|
| admin | ADMIN | 1 | tKjmhpeJm3Qe |
| organisateur | ORGANISATEUR | 2 | kVFCtuBu-QPh |
| participant | PARTICIPANT | 123 | adoCtPjX0H3M |

## Lancer Keycloak (sans Docker)
```
cd keycloak-26.8.2\bin
set KC_BOOTSTRAP_ADMIN_USERNAME=admin&& set KC_BOOTSTRAP_ADMIN_PASSWORD=admin&& kc.bat start-dev --http-port=9090
```

## Importer le realm
Console `http://localhost:9090` > liste des realms > **Create realm** > choisir `realm-events.json` > **Create**.

## Obtenir un token (exemple PowerShell)
```
$r = Invoke-RestMethod -Method Post -Uri http://localhost:9090/realms/events/protocol/openid-connect/token -Body @{client_id="events-app"; grant_type="password"; username="organisateur"; password="<mot de passe>"}
$r.access_token
```
Puis envoyer l'en-tete `Authorization: Bearer <token>` (via la gateway ou en direct).
