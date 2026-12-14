# Config Server (Configuration Centralisée)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot, Spring Cloud Config Server.
- **Rôle :** Serveur destiné à centraliser et distribuer les fichiers de configuration externalisés de l'ensemble des microservices de la plateforme.

---

## État d'Avancement

* **Réalisé** : Spring Cloud Config Server (mode `native`). Les fichiers servis sont situés dans `src/main/resources/config/` (`application.yml` commun à tous les services, ou `<nom-du-service>.yml` pour un service précis).
* **Branché sur** : API Gateway, Événements, Compétitions, Sponsors, Feedback, Planning et Fidélité (`spring.config.import=optional:configserver:...`).
* **Lancement** : `mvn clean package -DskipTests` puis `docker compose up -d --build` à la racine. Endpoint de test : `/application/default`.
