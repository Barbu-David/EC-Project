# ---- build ----
FROM eclipse-temurin:17-jdk AS builder
WORKDIR /app
COPY . .
# Windows line endings would break the Gradle wrapper script
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

# ---- tests: docker compose run --rm tests ----
FROM builder AS test
CMD ["./gradlew", "test", "--no-daemon"]

# ---- application jar ----
FROM builder AS jar
RUN ./gradlew bootJar --no-daemon -x test \
    && cp "$(find build/libs -name '*.jar' ! -name '*-plain.jar' | head -n 1)" /app/app.jar

# ---- runtime ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=jar /app/app.jar app.jar
# the SQLite database and uploaded images live here (a mounted volume)
ENV DATA_DIR=/app/data
RUN mkdir -p /app/data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
