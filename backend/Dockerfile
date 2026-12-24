
# ---- build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY settings.xml /root/.m2/settings.xml
COPY pom.xml .

RUN mvn -q dependency:go-offline

COPY src ./src
RUN mvn -q package -Dmaven.test.skip=true

# ---- run stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN useradd -r appuser
COPY --from=build /app/target/insurance-claims-1.0.0.jar app.jar

USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
