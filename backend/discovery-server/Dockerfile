FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
ENV MAVEN_OPTS="-Xmx320m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -XX:+UseSerialGC"
COPY pom.xml .
COPY backend/discovery-server/pom.xml backend/discovery-server/
COPY backend/discovery-server/src/main backend/discovery-server/src/main
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -f backend/discovery-server/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/backend/discovery-server/target/*.jar app.jar
USER 10001
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "app.jar"]
