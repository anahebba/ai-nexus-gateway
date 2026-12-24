# Stage 1: build the jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

# Stage 2: run it on a smaller image, without Maven or the source code
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system nexus
COPY --from=build /app/target/*.jar app.jar
USER nexus
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
