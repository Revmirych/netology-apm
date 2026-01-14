FROM maven:3.8.4-openjdk-17 AS builder

WORKDIR /app
COPY . .

RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jdk-focal

WORKDIR /app

COPY --from=builder /app/target/data-parser-1.0.0.jar app.jar

EXPOSE 80

ENTRYPOINT ["java", "-jar", "app.jar"]