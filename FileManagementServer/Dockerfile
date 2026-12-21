# ===================================================================
# Multi-stage Dockerfile for FileManagementServer (Spring Boot)
# ===================================================================

# Stage 1: Build the application using Maven & Java 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Cache Maven dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build production JAR
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Minimal runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Install curl for container health check
RUN apk add --no-cache curl

# Copy compiled JAR from builder stage
COPY --from=builder /build/target/file-management-server-*.jar app.jar

# Create persistent storage folder for uploaded documents/media
RUN mkdir -p /app/storage

EXPOSE 8443

# JVM memory and performance flags
ENTRYPOINT ["java", "-XX:InitialRAMPercentage=25.0", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
