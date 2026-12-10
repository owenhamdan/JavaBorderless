# Role 03: container image for cloud deployment.
# Stage 1 builds the jar with Maven. Stage 2 runs it on a small Java 17 runtime image.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Download dependencies first, so Docker can cache them between builds.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/borderless-eligibility-1.0.0.jar app.jar
# The app reads the PORT environment variable (see application.properties).
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
