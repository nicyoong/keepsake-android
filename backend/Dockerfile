# Build stage. The wrapper downloads Gradle and the dependencies.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY . .
RUN chmod +x gradlew && ./gradlew :server:app:bootJar --no-daemon

# Runtime stage. Only the jar and a JRE are shipped.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --home-dir /app --shell /usr/sbin/nologin keepsake \
    && chown keepsake:keepsake /app
COPY --from=build --chown=keepsake:keepsake /workspace/server/app/build/libs/keepsake-server.jar /app/keepsake-server.jar
USER keepsake
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/api/v1/health/ready || exit 1
ENTRYPOINT ["java", "-jar", "/app/keepsake-server.jar"]
