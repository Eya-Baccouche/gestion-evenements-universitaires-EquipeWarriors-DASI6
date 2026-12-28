FROM eclipse-temurin:17
EXPOSE 8090
ENV EUREKA_HOST=host.docker.internal
ENV EUREKA_INSTANCE_IP_ADDRESS=host.docker.internal
ENV KEYCLOAK_INTERNAL_URL=http://host.docker.internal:9090
ENV KEYCLOAK_JWK_URI=http://host.docker.internal:9090/realms/events/protocol/openid-connect/certs
ADD target/api-gateway-0.0.1-SNAPSHOT.jar api-gateway.jar
ENTRYPOINT ["java", "-jar", "api-gateway.jar"]
