# Build stage
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src

# Descriptor first, so a source change does not discard the dependency layer.
COPY mvnw ./
COPY .mvn/ ./.mvn/
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

COPY src/ ./src/

# Both suites already ran in the pipeline before this image is built.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -Dmaven.test.skip=true -Dspotless.check.skip=true package

# Runtime stage
FROM eclipse-temurin:25-jre-alpine AS runtime

# The published tag lags Alpine's security fixes.
RUN apk --no-cache upgrade

WORKDIR /app

# Run as nobody rather than root, which the base image leaves as the default.
RUN addgroup -S tokooos && adduser -S tokooos -G tokooos
USER tokooos

COPY --from=build /src/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
