# Style du TP : mvn clean install avant, puis docker build -t config-server .
FROM eclipse-temurin:17
EXPOSE 8888
ADD target/config-server-0.0.1-SNAPSHOT.jar config-server.jar
ENTRYPOINT ["java", "-jar", "config-server.jar"]
