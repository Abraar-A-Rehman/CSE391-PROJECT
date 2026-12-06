# Production image: builds the React app, packages it inside the Spring Boot JAR, runs on a JRE.
# Build:  docker build -t client-app .
# Run:    docker run -p 8080:8080 --env-file .env client-app

# 1) Frontend
FROM node:22-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Backend (tests run in CI against a real MySQL; see .github/workflows/ci.yml)
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY database/migrations /app/database/migrations
COPY --from=frontend /app/frontend/dist /app/frontend/dist
RUN mvn -B -q -DskipTests package

# 3) Runtime
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY --from=backend /app/backend/target/backend-1.0.0.jar app.jar
USER appuser
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
