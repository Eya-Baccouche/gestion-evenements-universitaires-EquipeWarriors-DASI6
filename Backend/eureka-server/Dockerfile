FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ADD target/eureka-server-1.0.0.jar eureka-server.jar
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "eureka-server.jar"]
