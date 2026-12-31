# Compiles only: the tests need Docker (Testcontainers) and run in ./gradlew build
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
COPY src/main src/main
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar --no-daemon

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --no-create-home finapp
COPY --from=build /app/build/libs/*.jar app.jar
USER finapp
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
