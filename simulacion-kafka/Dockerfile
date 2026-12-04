FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -q -pl simulacion-kafka -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/simulacion-kafka/target/simulacion-kafka.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
