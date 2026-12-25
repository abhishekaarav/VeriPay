FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
ENV MAVEN_OPTS="-Xmx512m -XX:ActiveProcessorCount=2"
COPY pom.xml .
COPY discovery-server/pom.xml discovery-server/
COPY api-gateway/pom.xml api-gateway/
COPY user-wallet-service/pom.xml user-wallet-service/
COPY payment-common/pom.xml payment-common/
COPY transaction-service/pom.xml transaction-service/
COPY fraud-detection-service/pom.xml fraud-detection-service/
COPY notification-service/pom.xml notification-service/
COPY genai-service/pom.xml genai-service/
COPY payment-common/src payment-common/src
COPY fraud-detection-service/src/main fraud-detection-service/src/main
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -pl fraud-detection-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/fraud-detection-service/target/*.jar app.jar
USER 10001
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
