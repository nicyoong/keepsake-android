# Build stage. The wrapper downloads Gradle and the dependencies.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY . .
RUN chmod +x gradlew && ./gradlew :server:app:bootJar --no-daemon

# Runtime stage. Only the jar and a JRE are shipped.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/server/app/build/libs/keepsake-server.jar /app/keepsake-server.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/keepsake-server.jar"]
