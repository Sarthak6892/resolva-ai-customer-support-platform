FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY support-service/pom.xml support-service/pom.xml
COPY knowledge-ai-service/pom.xml knowledge-ai-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml

RUN mvn -B -pl auth-service dependency:go-offline

COPY auth-service/src auth-service/src
RUN mvn -B -pl auth-service clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app

COPY --from=build /workspace/auth-service/target/auth-service-*.jar app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
