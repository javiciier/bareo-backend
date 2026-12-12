# Stage 1: builder - Build the app and extract the app layers
FROM maven:3.10-amazoncorretto-25-alpine AS builder
WORKDIR /builder

# Download dependencies
# COPY creates a cacheable layer: every time its file changes, it rebuilds the cache
COPY pom.xml .
RUN mvn dependency:go-offline -B -P'dockerizable,!testing -B'

# Copy source code
COPY lombok.config .
COPY dev_tools/config/spotless ./dev_tools/config/spotless
COPY src ./src

# Package application
ARG JAR_FILE=bareo-backend.jar
RUN mvn package -DskipTests -P'dockerizable,!testing -B'
COPY target/*.jar ./${JAR_FILE}

# Extract the layered JAR content
RUN java -Djarmode=tools -jar ${JAR_FILE} extract --layers --destination extracted

# ---

# Stage 2 final image - Use a JRE to run the app
FROM amazoncorretto:25-alpine
WORKDIR /application

ARG APP_VERSION=0.0.1-SNAPSHOT

# Metadata labels (OpenContainers)
LABEL org.opencontainers.image.title="Bareo Backend"
LABEL org.opencontainers.image.version="${APP_VERSION}"

# Create a non-root user to run app securely
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy the JAR layers in the correct order, so the cache is optimized
COPY --chown=appuser:appgroup --from=builder /builder/extracted/dependencies/ ./
COPY --chown=appuser:appgroup --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --chown=appuser:appgroup --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --chown=appuser:appgroup --from=builder /builder/extracted/application/ ./

USER appuser

# Run app using the SpringBoot launcher
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]