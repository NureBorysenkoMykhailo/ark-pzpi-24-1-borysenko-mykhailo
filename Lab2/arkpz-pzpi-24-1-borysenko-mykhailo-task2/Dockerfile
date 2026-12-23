# Build stage: compiles the application with Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

# Runtime stage: JRE only, runs as an unprivileged user.
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 geopass
USER geopass
WORKDIR /app
COPY --from=build /src/target/geopass-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
