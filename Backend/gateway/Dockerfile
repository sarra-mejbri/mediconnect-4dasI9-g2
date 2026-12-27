# Image de gateway (format de l'atelier Docker)
FROM eclipse-temurin:17
EXPOSE 8080
ADD target/gateway-0.0.1-SNAPSHOT.jar gateway.jar
ENTRYPOINT ["java", "-jar", "gateway.jar"]
