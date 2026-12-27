# Stage 1: Build runnable JAR with Maven & JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package -DskipTests

# Stage 2: Minimal Java 21 runtime image
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/wine-shop-backend-1.0.0.jar app.jar
EXPOSE 8089
ENV PORT=8089
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT} -jar app.jar"]
