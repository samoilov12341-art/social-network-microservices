FROM gradle:8.7-jdk21 AS build

WORKDIR /app

COPY . .

RUN gradle clean bootJar --no-daemon

FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8765

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]