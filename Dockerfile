# Multi-stage Docker build for the pure Java Spring Boot + Thymeleaf frontend
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests clean package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV PORT=8080
ENV BACKEND_URL=http://localhost:5000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
