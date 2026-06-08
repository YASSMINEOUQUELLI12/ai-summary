# Build context: repository root
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /w
COPY pom.xml .
COPY ai-summary-service ./ai-summary-service
RUN mvn -B -q -f ai-summary-service/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /w/ai-summary-service/target/ai-summary-service-0.0.1-SNAPSHOT.jar app.jar

ENV OLLAMA_BASE_URL=http://host.docker.internal:11434 \
    OLLAMA_MODEL=llama3

EXPOSE 8089

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
