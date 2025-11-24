# Multi-stage build for API Gateway
# Stage 1: Build
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy Maven wrapper and pom files first for better caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY shared/common-dto/pom.xml shared/common-dto/
COPY shared/security-lib/pom.xml shared/security-lib/
COPY shared/event-schemas/pom.xml shared/event-schemas/
COPY services/api-gateway/pom.xml services/api-gateway/

# Download dependencies (cached layer)
RUN ./mvnw dependency:go-offline -pl services/api-gateway -am -B

# Copy source code
COPY shared/ shared/
COPY services/api-gateway/src services/api-gateway/src

# Build the application
RUN ./mvnw package -pl services/api-gateway -am -DskipTests -B

# Extract layers for better caching
WORKDIR /app/services/api-gateway
RUN java -Djarmode=layertools -jar target/*.jar extract

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine

# Add non-root user for security
RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

# Copy layers from builder
COPY --from=builder /app/services/api-gateway/dependencies/ ./
COPY --from=builder /app/services/api-gateway/spring-boot-loader/ ./
COPY --from=builder /app/services/api-gateway/snapshot-dependencies/ ./
COPY --from=builder /app/services/api-gateway/application/ ./

# Set ownership
RUN chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# JVM options
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Djava.security.egd=file:/dev/./urandom"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
