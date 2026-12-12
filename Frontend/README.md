# Frontend Client (Application Web)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** React, Vite, Tailwind CSS.
- **Rôle :** Interface web unique dédiée aux acteurs du campus (étudiants/participants, organisateurs/administrateurs, intervenants/jurys et sponsors) consommant exclusivement l'**API Gateway** sécurisée par **Keycloak**.

---

## Intégration avec le Backend

* Toutes les requêtes HTTP du front-end transitent par l'[**API Gateway**](../Backend/api-gateway/README.md) avec authentification OAuth 2.0 / OpenID Connect (**Keycloak**, realm `events`).
* Les contrats d'API de l'ensemble des microservices sont consultables sur le portail Swagger unifié (`/swagger-ui.html`).
