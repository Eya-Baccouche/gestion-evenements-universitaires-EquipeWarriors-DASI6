# Dockerfile du TP "Dockerisation d'un MS" (meme style que Fidelite et Sponsors).
# Avant le build : mvn clean install  (cree target/feedback-0.0.1-SNAPSHOT.jar)
#   docker build -t feedback .
FROM eclipse-temurin:17
EXPOSE 8084
ADD target/feedback-0.0.1-SNAPSHOT.jar feedback.jar
ENTRYPOINT ["java", "-jar", "feedback.jar"]
