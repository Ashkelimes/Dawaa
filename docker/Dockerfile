# One Dockerfile for every Spring Boot service (same recipe as Lab 10).
# The jar must already exist: run "mvn clean package -DskipTests" in the repository root first.
FROM eclipse-temurin:17-jre
ARG SERVICE
COPY ${SERVICE}/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]