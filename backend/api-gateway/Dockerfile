FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
ENV MAVEN_OPTS="-Xmx320m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -XX:+UseSerialGC"
COPY pom.xml .
COPY backend/api-gateway/pom.xml backend/api-gateway/
COPY backend/api-gateway/src/main backend/api-gateway/src/main
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -f backend/api-gateway/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/backend/api-gateway/target/*.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
