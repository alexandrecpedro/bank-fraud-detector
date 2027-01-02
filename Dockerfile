# syntax=docker/dockerfile:1

# ---- Build ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
# Tests run in CI: they need Docker (Testcontainers), unavailable during the image build.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -Dmaven.test.skip=true
RUN java -Djarmode=tools -jar target/bank-fraud-detector-*.jar extract --layers --destination extracted \
    && mv extracted/application/bank-fraud-detector-*.jar extracted/application/application.jar

# ---- Runtime ----
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd --system --create-home --uid 10001 spring

# From the least to the most frequently changed layer, to reuse the cache.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

# The app writes its secret keys here. A new volume mounted on it inherits this ownership.
RUN mkdir -p /app/secrets && chown 10001 /app/secrets && chmod 700 /app/secrets

USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "application.jar"]
