# Stage 1: build the React console
FROM node:24-slim AS console
WORKDIR /console
COPY console/package.json console/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY console .
RUN npm run build

# Stage 2: build the jar, with the console inside
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
COPY --from=console /console/dist src/main/resources/static/console
RUN mvn -B -q package -DskipTests

# Stage 3: run it on a smaller image, without Maven or the source code
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system nexus
COPY --from=build /app/target/*.jar app.jar
USER nexus
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
