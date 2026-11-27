# Stage 1: Build the JAR with Maven and Java 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Run the JAR using a lightweight Java 25 JRE
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/scms-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx350m", "-jar", "app.jar"]