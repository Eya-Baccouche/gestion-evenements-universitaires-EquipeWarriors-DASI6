# Eureka Server (Service Discovery)

- **Projet :** Gestion des Événements Universitaires (ESPRIT - 4DAS6)
- **Équipe :** Warriors
- **Technologies :** Spring Boot 3.2.5, Spring Cloud Netflix Eureka Server 2023.0.1, Spring Boot Actuator, Java 17/21, Docker.
- **Rôle :** Annuaire centralisé et serveur de découverte dynamique pour l'ensemble des microservices de la plateforme (Java Spring Boot et Python FastAPI).

---

## Fonctionnalités Clés

* Enregistrement automatique et dynamique de chaque instance de microservice au démarrage.
* Surveillance de la disponibilité en temps réel via les *heartbeats* et renouvellements de bail (*lease*).
* Résolution dynamique des adresses réseau pour l'**API Gateway** (`lb://<service-id>`), **OpenFeign** et le client HTTP du microservice **Logistique**.
* Exposition du endpoint de santé `/actuator/health` pour la supervision.

---

## Lancement Local

### Depuis IntelliJ IDEA
1. Importer `pom.xml` comme projet Maven (**Maven > Reload Project**).
2. Exécuter la classe principale `EurekaServerApplication.java`.

### Depuis le terminal
```powershell
mvn clean spring-boot:run
```

Une fois démarré, l'interface web d'administration Eureka permet de visualiser en direct l'état (`UP`) de tous les microservices enregistrés.

---

## Conteneurisation (Docker)

Le service dispose d'un [`Dockerfile`](Dockerfile) basé sur `eclipse-temurin:17` empaquetant son archive exécutable `eureka-server-0.0.1-SNAPSHOT.jar` :

1. Générer le `.jar` via Maven (`clean` puis `install`).
2. Construire l'image ou lancer via le `docker-compose.yml` racine :
   ```powershell
   docker build -t eureka-server ./Backend/eureka-server
   # ou depuis la racine du projet :
   docker compose up -d --build eureka-server
   ```

---

## Enregistrer un Microservice auprès d'Eureka

1. **Dépendance dans `pom.xml` :**
   ```xml
   <dependency>
       <groupId>org.springframework.cloud</groupId>
       <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
   </dependency>
   ```

2. **Propriétés dans `application.properties` :**
   ```properties
   spring.application.name=votre-service
   eureka.client.service-url.defaultZone=http://${EUREKA_HOST:localhost}:${EUREKA_PORT}/eureka/
   eureka.instance.prefer-ip-address=true
   ```

3. **Annotation sur la classe principale :** ajouter `@EnableDiscoveryClient` au-dessus de `@SpringBootApplication`.
