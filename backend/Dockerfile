# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace
ARG SERVICE
COPY backend/ backend/
RUN --mount=type=cache,target=/root/.gradle \
    test -n "$SERVICE" && \
    sh backend/auth-service/gradlew -p "backend/$SERVICE" --no-daemon clean build && \
    mkdir /artifact && \
    find "backend/$SERVICE/build/libs" -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -exec cp '{}' /artifact/app.jar \; && \
    test -s /artifact/app.jar

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build --chown=10001:10001 /artifact/app.jar /app/app.jar
USER 10001:10001
ENV SERVER_PORT=8080 JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=12 \
    CMD curl -fsS "http://127.0.0.1:${SERVER_PORT}/actuator/health" >/dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
