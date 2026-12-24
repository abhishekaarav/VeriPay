FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY user-wallet-service/pom.xml user-wallet-service/
COPY user-wallet-service/src user-wallet-service/src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -f user-wallet-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/user-wallet-service/target/*.jar app.jar
USER 10001
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
