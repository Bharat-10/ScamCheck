# builds the page, puts it inside the backend, and runs both on one port
FROM node:22-slim AS page
WORKDIR /page
COPY frontend/package*.json ./
RUN npm ci
COPY frontend .
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS app
WORKDIR /app
COPY backend/pom.xml .
COPY backend/src src
COPY --from=page /page/dist src/main/resources/static
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=app /app/target/*.jar app.jar
# the free server has 512 MB
CMD ["java", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=50", "-jar", "app.jar"]
