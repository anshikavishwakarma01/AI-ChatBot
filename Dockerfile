# For deploying on Render (Docker). Set the env variables in the Render dashboard.
FROM maven:3.9-eclipse-temurin-8 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=build /app/target/chatbot.jar chatbot.jar
CMD ["java", "-jar", "chatbot.jar"]
