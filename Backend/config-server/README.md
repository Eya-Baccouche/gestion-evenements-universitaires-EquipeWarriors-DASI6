# Config Server (Configuration Centralisée)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot, Spring Cloud Config Server.
- **Rôle :** Serveur destiné à centraliser et distribuer les fichiers de configuration externalisés de l'ensemble des microservices de la plateforme.

---

## État d'Avancement

* Module prévu dans l'architecture globale du projet ; les configurations courantes sont actuellement portées par les profils applicatifs de chaque microservice et par les variables d'environnement de [`docker-compose.yml`](../../docker-compose.yml).
