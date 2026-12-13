FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml ./
COPY identity identity
COPY catalog catalog
COPY inventory inventory
COPY orders orders
COPY ecommerce-app ecommerce-app
# Tests need a Docker daemon (Testcontainers), so they run outside the image build.
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system app
USER app
COPY --from=build /src/ecommerce-app/target/ecommerce-app-*.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
