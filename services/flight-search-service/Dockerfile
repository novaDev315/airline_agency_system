# =============================================================================
# Flight Search Service Dockerfile
# Multi-stage build for optimized image size
# =============================================================================

# -----------------------------------------------------------------------------
# Stage 1: Build
# -----------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy parent POM and service POM for dependency resolution
COPY pom.xml /app/parent-pom.xml
COPY services/flight-search-service/pom.xml /app/pom.xml

# Download dependencies (cached layer)
RUN mvn dependency:go-offline -B \
    -f /app/pom.xml \
    -Dmaven.repo.local=/app/.m2

# Copy source code
COPY services/flight-search-service/src /app/src

# Build the application
RUN mvn clean package -DskipTests -B \
    -f /app/pom.xml \
    -Dmaven.repo.local=/app/.m2

# Extract layered JAR for optimized Docker layers
RUN java -Djarmode=layertools -jar target/*.jar extract

# -----------------------------------------------------------------------------
# Stage 2: Runtime
# -----------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine

# Add labels for container metadata
LABEL maintainer="Airline Booking System <support@airline.com>"
LABEL version="1.0.0"
LABEL description="Flight Search Service - GDS Integration and Caching"

# Create non-root user for security
RUN addgroup -g 1000 appgroup && \
    adduser -u 1000 -G appgroup -s /bin/sh -D appuser

WORKDIR /app

# Copy layered JAR from builder
COPY --from=builder /app/dependencies/ ./
COPY --from=builder /app/spring-boot-loader/ ./
COPY --from=builder /app/snapshot-dependencies/ ./
COPY --from=builder /app/application/ ./

# Set ownership to non-root user
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose service port
EXPOSE 8082

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8082/actuator/health || exit 1

# JVM tuning for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:InitialRAMPercentage=50.0 \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=200 \
    -Djava.security.egd=file:/dev/./urandom \
    -Dspring.profiles.active=prod"

# Start the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
