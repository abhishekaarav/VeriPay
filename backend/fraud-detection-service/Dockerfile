FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
ENV MAVEN_OPTS="-Xmx320m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -XX:+UseSerialGC"
COPY pom.xml .
COPY backend/discovery-server/pom.xml backend/discovery-server/
COPY backend/api-gateway/pom.xml backend/api-gateway/
COPY backend/user-wallet-service/pom.xml backend/user-wallet-service/
COPY backend/payment-common/pom.xml backend/payment-common/
COPY backend/transaction-service/pom.xml backend/transaction-service/
COPY backend/fraud-detection-service/pom.xml backend/fraud-detection-service/
COPY backend/notification-service/pom.xml backend/notification-service/
COPY backend/payment-common/src/main backend/payment-common/src/main
COPY backend/fraud-detection-service/src/main backend/fraud-detection-service/src/main
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -pl backend/fraud-detection-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/backend/fraud-detection-service/target/*.jar app.jar
USER 10001
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
