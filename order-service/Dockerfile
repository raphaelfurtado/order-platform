# Build context: repository root
FROM eclipse-temurin:25.0.5_8-jdk-noble AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY order-service/pom.xml order-service/
COPY order-service/src/main order-service/src/main
RUN --mount=type=cache,target=/root/.m2 \
    sh mvnw -B -ntp -pl order-service -am package -Dmaven.test.skip=true

FROM eclipse-temurin:25.0.5_8-jre-noble
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home app
COPY --from=build /workspace/order-service/target/order-service.jar app.jar
USER 10001
# Inside a container, the published ports decide who can connect.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
