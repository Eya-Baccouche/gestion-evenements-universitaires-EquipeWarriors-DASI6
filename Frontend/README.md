# Frontend Client — ESPRIT Campus Events

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** React 18, Vite, Tailwind CSS, React Router, `keycloak-js` (OAuth 2.0 / OIDC + PKCE), Axios, Lucide Icons, Docker (Nginx).
- **Rôle :** Application web unifiée dédiée aux acteurs du campus (étudiants, organisateurs, jurys/intervenants et sponsors) consommant exclusivement l'**API Gateway** sécurisée par **Keycloak**.

---

## Architecture Modulaire (Miroir du `Backend/`)

Chaque microservice dispose de son propre dossier autonome sous `src/modules/` regroupant son client API et son interface, afin de faciliter le travail en équipe sans conflit Git :

```text
Frontend/
├── public/
│   ├── esprit-logo.png            # Logo officiel ESPRIT (PNG transparent)
│   └── runtime-config.js          # Configuration injectée en environnement Cloud
├── src/
│   ├── core/                      # Socle commun (authentification, HTTP, thème, UI)
│   │   ├── auth/                  # keycloak.js, AuthContext.jsx (PKCE + persistance session)
│   │   ├── config/                # appConfig.js (résolution dynamique local / VPN / Cloud)
│   │   ├── http/                  # api.js (Axios + intercepteur Bearer JWT & rôles)
│   │   ├── theme/                 # ThemeContext.jsx (bascule Clair / Sombre Glassy)
│   │   └── ui/                    # AppShell.jsx, CampusBackground.jsx, UI.jsx
│   └── modules/                   # 1 dossier dédié par microservice (miroir de Backend/)
│       ├── landing/               # LandingPage.jsx (vitrine publique campus)
│       ├── dashboard/             # DashboardPage.jsx (vue consolidée)
│       ├── evenements/            # evenementsApi.js + EventsPage.jsx
│       ├── competitionEquipe/     # competitionsApi.js + CompetitionsPage.jsx
│       ├── planning/              # planningApi.js + PlanningPage.jsx
│       ├── sponsors/              # sponsorsApi.js + PartnersPage.jsx
│       ├── logistique/            # logistiqueApi.js + LogisticsPage.jsx
│       ├── feedback/              # feedbackApi.js + SpeakersFeedbackPage.jsx
│       └── fidelite/              # fideliteApi.js + LoyaltyPage.jsx
├── Dockerfile                     # Build multi-étapes Node + Nginx
└── nginx.conf                     # Routage SPA (rechargement direct sur toutes les routes)
```

---

## Fonctionnalités Clés

* **Authentification Keycloak (`keycloak-js` — Client public `frontend`, PKCE `S256`) :** connexion unifiée, auto-inscription, persistance de session au rafraîchissement (`F5`), adaptation aux rôles (`ADMIN`, `ORGANISATEUR`, `JURY`, `SPONSOR`, `ETUDIANT`) et déconnexion.
* **Design Glassy ESPRIT (Clair & Sombre) :** switch Clair / Sombre mémorisé, logo officiel ESPRIT et cohérence complète avec le thème Keycloak personnalisé `esprit-campus`.
* **Navigation & État persistés dans l'URL :** sélection d'élément, onglets et filtres conservés lors d'un rechargement ou d'un retour navigateur.

---

## Lancement Local

```powershell
cd Frontend
npm install
npm run dev
```

## Build & Conteneurisation (Docker / Nginx)

```powershell
cd Frontend
npm run build
docker build -t warriors-frontend .
```
