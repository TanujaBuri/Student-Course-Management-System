# Stage 1: Build the JAR with Maven and Java 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml docker-settings.xml ./
COPY src ./src
RUN mvn -s docker-settings.xml clean package -DskipTests -B \
    -Dmaven.artifact.threads=2 -Daether.connector.http.retryHandler.count=6 \
 || mvn clean package -DskipTests -B \
    -Dmaven.artifact.threads=1 -Daether.connector.http.retryHandler.count=6

# Stage 2: Run the JAR using a lightweight Java 25 JRE
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/scms-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx350m", "-jar", "app.jar"]