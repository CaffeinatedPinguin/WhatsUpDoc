# Built from the repository root: docker build -f ops/app/backend.Dockerfile .
FROM eclipse-temurin:25-jdk AS build
RUN apt-get update && apt-get install -y --no-install-recommends unzip ca-certificates && rm -rf /var/lib/apt/lists/*
WORKDIR /src
COPY mvnw pom.xml lombok.config ./
COPY .mvn .mvn
COPY config config
COPY backend backend
# Tests and style checks belong to CI; the image build only packages.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -q -Dmaven.test.skip=true package

FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
RUN addgroup -S whatsupdoc && adduser -S -G whatsupdoc whatsupdoc
WORKDIR /app
COPY --from=build /src/backend/target/whatsupdoc.jar /app/whatsupdoc.jar
USER whatsupdoc
# One JSON line per log entry in the Elastic Common Schema format.
ENV LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/whatsupdoc.jar"]
