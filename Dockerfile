# Stage 1: build the React frontend
FROM node:20-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
# Vite is configured to output to ../src/main/resources/static; in Docker we
# just need the built files, so build to the default dist via override below.
RUN mkdir -p /app/src/main/resources/static && npm run build

# Stage 2: build the Spring Boot jar (with the UI inside static/)
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY pom.xml ./
RUN mvn -q dependency:go-offline -DskipTests || true
COPY src ./src
COPY --from=frontend /app/src/main/resources/static ./src/main/resources/static
RUN mvn -q package -DskipTests

# Stage 3: small runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=backend /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
