FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build

COPY pom.xml .

COPY transaction-service-domain ./transaction-service-domain
COPY transaction-service-adapter ./transaction-service-adapter
COPY transaction-service-delivery ./transaction-service-delivery

RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /build/transaction-service-delivery/target/*-SNAPSHOT.jar /app/app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]