# Сборка (Maven) и запуск (Java 17) — для деплоя на Render
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/studyspace-1.0.0.jar app.jar
ENV PORT=8080
CMD ["sh", "-c", "java -Dserver.port=$PORT -jar app.jar"]
