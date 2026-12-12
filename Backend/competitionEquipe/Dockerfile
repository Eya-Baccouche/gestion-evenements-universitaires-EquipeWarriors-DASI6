FROM eclipse-temurin:17
EXPOSE 8082
ENV DB_HOST=host.docker.internal
ENV DB_PORT=5434
ENV EUREKA_HOST=host.docker.internal
ENV EUREKA_INSTANCE_IP_ADDRESS=host.docker.internal
ENV RABBITMQ_HOST=host.docker.internal
ENV KEYCLOAK_JWK_URI=http://host.docker.internal:9090/realms/events/protocol/openid-connect/certs
ADD target/competitionEquipe-0.0.1-SNAPSHOT.jar competitionEquipe.jar
ENTRYPOINT ["java", "-jar", "competitionEquipe.jar"]
