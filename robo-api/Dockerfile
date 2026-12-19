FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
COPY selectors.yml ./selectors.yml
RUN mvn -B clean package -DskipTests

FROM mcr.microsoft.com/playwright/java:v1.51.0-noble
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/target/*.jar app.jar
COPY selectors.yml ./selectors.yml
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
