# syntax=docker/dockerfile:1

# ---- Build stage -------------------------------------------------------------
# Builds every module of the Maven reactor once. This stage does not depend on
# SERVICE_MODULE, so when Compose builds all six images BuildKit runs it a single
# time and reuses the result. The Maven repository is kept in a BuildKit cache
# mount so dependencies are only downloaded on the first build.
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

# ---- Runtime stage -----------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
ARG SERVICE_MODULE
RUN test -n "${SERVICE_MODULE}" || (echo "Build arg SERVICE_MODULE is required" && exit 1)
COPY --from=build /workspace/${SERVICE_MODULE}/target/${SERVICE_MODULE}-1.0.0.jar /app/app.jar
USER app
# Each module listens on its own server.port (gateway 8080, Eureka 8761, services 8081-8084).
# Extra JVM flags can be supplied at runtime through JAVA_TOOL_OPTIONS.
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/app.jar"]
