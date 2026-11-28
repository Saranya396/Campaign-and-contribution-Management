# Build one selected Spring Boot module from the Maven reactor.
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY campaign-service/pom.xml campaign-service/pom.xml
COPY contribution-service/pom.xml contribution-service/pom.xml
COPY payment-service/pom.xml payment-service/pom.xml
RUN mvn -B -N dependency:go-offline
COPY . .
ARG SERVICE_MODULE
RUN mvn -B -pl ${SERVICE_MODULE} -am -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
ARG SERVICE_MODULE
COPY --from=build /workspace/${SERVICE_MODULE}/target/${SERVICE_MODULE}-1.0.0.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/app.jar"]
