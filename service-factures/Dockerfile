# Étape 1 : compiler et tester (les tests en échec arrêtent la construction)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q package

# Étape 2 : image finale, sans Maven ni code source
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/service-factures.jar app.jar
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
