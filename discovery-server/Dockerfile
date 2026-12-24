FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY discovery-server/pom.xml discovery-server/
COPY discovery-server/src discovery-server/src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -f discovery-server/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/discovery-server/target/*.jar app.jar
USER 10001
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "app.jar"]
