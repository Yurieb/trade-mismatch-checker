# 1. Build the page
FROM node:22-slim AS frontend
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Build the Java app, with the page inside it so there is only one thing to run
FROM eclipse-temurin:21-jdk AS backend
WORKDIR /app/backend
COPY backend/mvnw backend/pom.xml ./
COPY backend/.mvn .mvn
RUN sh mvnw -B -ntp dependency:go-offline
COPY backend/src src
COPY sample-data ../sample-data
COPY --from=frontend /app/dist src/main/resources/static
# The tests need a database, so GitHub Actions runs them instead
RUN sh mvnw -B -ntp package -DskipTests

# 3. The final image only has Java and the app
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend /app/backend/target/backend-0.0.1-SNAPSHOT.jar app.jar
RUN useradd --system app
USER app
# Settings for a small server with 512 MB of memory
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:MaxRAMPercentage=50 -XX:TieredStopAtLevel=1"
EXPOSE 8081
CMD ["java", "-jar", "app.jar"]
