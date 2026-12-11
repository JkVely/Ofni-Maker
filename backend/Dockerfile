# ================================================================
# OFNI-Maker Backend — Multi-stage Dockerfile
# Stage 1: Build (Maven + Java 25)
# Stage 2: Runtime (JRE slim)
# ================================================================

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# Cache de dependencias Maven (capa separada para rebuilds rápidos)
COPY pom.xml .
RUN mvn -B dependency:go-offline -q

COPY src ./src
RUN mvn -B package -DskipTests -q

# ================================================================
FROM eclipse-temurin:25-jdk AS runtime
WORKDIR /app

# Usuario no-root para correr la app (mejor práctica de seguridad)
RUN groupadd -r ofni && useradd -r -g ofni ofni

COPY --from=build /app/target/*.jar app.jar
RUN chown -R ofni:ofni /app

USER ofni

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
  CMD wget -q --spider http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar", "--spring.profiles.active=local,docker"]
