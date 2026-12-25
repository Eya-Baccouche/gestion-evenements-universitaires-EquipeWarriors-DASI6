FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ADD target/planning-1.0.0.jar planning.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "planning.jar"]
