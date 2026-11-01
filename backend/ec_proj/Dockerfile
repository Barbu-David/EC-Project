# BUILD STAGE
FROM eclipse-temurin:17-jdk AS builder

WORKDIR /app

COPY . .

# Normalize Windows line endings and make Gradle executable
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

# Build Spring Boot application
RUN ./gradlew bootJar --no-daemon -x test

# RUNTIME STAGE
FROM eclipse-temurin:17-jre

WORKDIR /app

RUN mkdir -p /app/data

COPY --from=builder /app/build/libs/ /tmp/build/

RUN JAR=$(find /tmp/build -maxdepth 1 -name "*.jar" ! -name "*-plain.jar" | head -n 1) \
    && test -n "$JAR" \
    && cp "$JAR" /app/app.jar \
    && rm -rf /tmp/build

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]