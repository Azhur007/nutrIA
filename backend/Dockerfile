# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN groupadd --system nutria && useradd --system --gid nutria --home-dir /app --shell /usr/sbin/nologin nutria \
    && mkdir -p /app/dados \
    && chown nutria:nutria /app/dados
WORKDIR /app
COPY --from=build /app/target/nutria-backend-*.jar /app/app.jar
USER nutria
ENV STORAGE_DIR=/app/dados
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.awt.headless=true", "-jar", "/app/app.jar"]
