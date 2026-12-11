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
# Valeurs par défaut prêtes pour un lancement direct depuis Docker Desktop (Optional settings -> Host port: 8082)
ENV DB_HOST=host.docker.internal \
    DB_PORT=5434 \
    DB_NAME=competitions_db \
    DB_USER=postgres \
    DB_PASSWORD=postgres \
    EUREKA_HOST=host.docker.internal \
    EUREKA_PORT=8761 \
    EUREKA_INSTANCE_IP_ADDRESS=host.docker.internal \
    RABBITMQ_HOST=host.docker.internal \
    RABBITMQ_PORT=5672 \
    RABBITMQ_USER=guest \
    RABBITMQ_PASS=guest
EXPOSE 8082
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS:-} -jar app.jar"]
