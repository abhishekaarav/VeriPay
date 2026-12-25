FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
ENV MAVEN_OPTS="-Xmx320m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -XX:+UseSerialGC"
COPY pom.xml .
COPY backend/user-wallet-service/pom.xml backend/user-wallet-service/
COPY backend/user-wallet-service/src/main backend/user-wallet-service/src/main
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -f backend/user-wallet-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/backend/user-wallet-service/target/*.jar app.jar
USER 10001
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
