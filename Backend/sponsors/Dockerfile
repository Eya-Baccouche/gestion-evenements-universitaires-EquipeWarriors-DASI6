# Stage 1 : Build de l'application avec Maven et Java 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# Stage 2 : Image d'execution legere Java 17 JRE
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/target/sponsors-*.jar app.jar

EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
