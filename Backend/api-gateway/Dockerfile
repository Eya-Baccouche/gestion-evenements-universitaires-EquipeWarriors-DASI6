# Stage 1 : Build Maven
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2 : Runtime léger JRE 17
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN apk add --no-cache curl
COPY --from=build /app/target/*.jar app.jar
# Valeurs par défaut prêtes pour un lancement direct depuis Docker Desktop (Optional settings -> Host port: 8090)
ENV EUREKA_HOST=host.docker.internal \
    EUREKA_PORT=8761 \
    EUREKA_INSTANCE_IP_ADDRESS=host.docker.internal \
    KEYCLOAK_JWK_URI=http://host.docker.internal:9090/realms/events/protocol/openid-connect/certs
EXPOSE 8090
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS:-} -jar app.jar"]
