<<<<<<< HEAD
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/*.jar /app/app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
=======
# Image de ms3-rendez-vous (format de l'atelier Docker)
FROM eclipse-temurin:17
EXPOSE 8083
ADD target/ms3-rendez-vous-0.0.1-SNAPSHOT.jar ms3-rendez-vous.jar
ENTRYPOINT ["java", "-jar", "ms3-rendez-vous.jar"]
>>>>>>> origin/main
