# Built from the repository root: docker build -f ops/app/backend.Dockerfile .
FROM eclipse-temurin:25-jdk@sha256:a3004be8af9de358fb952d3535a3c3475d16d32430b9dff29f91a6fb8f9c8677 AS build
RUN apt-get update && apt-get install -y --no-install-recommends unzip ca-certificates && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY mvnw pom.xml lombok.config ./
COPY .mvn .mvn
COPY config config
COPY backend backend
# Tests and style checks belong to CI; the image build only packages.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -q -Dmaven.test.skip=true package
COPY ops/app/Health.java ./
RUN javac -d /health Health.java

FROM gcr.io/distroless/java25-debian13:nonroot@sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca
WORKDIR /app
COPY --from=build /health /app
COPY --from=build /src/backend/target/whatsupdoc.jar /app/whatsupdoc.jar
USER nonroot
# One JSON line per log entry in the Elastic Common Schema format.
ENV LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/whatsupdoc.jar"]
