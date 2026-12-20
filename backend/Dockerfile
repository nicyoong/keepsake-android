# Build stage. The wrapper downloads Gradle and the dependencies.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY . .
RUN chmod +x gradlew && ./gradlew :server:app:bootJar --no-daemon

# Runtime stage. Only the jar and a JRE are shipped.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --home-dir /app --shell /usr/sbin/nologin keepsake \
    && chown keepsake:keepsake /app
COPY --from=build --chown=keepsake:keepsake /workspace/server/app/build/libs/keepsake-server.jar /app/keepsake-server.jar
USER keepsake
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/keepsake-server.jar"]
