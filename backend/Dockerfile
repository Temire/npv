# syntax=docker/dockerfile:1.7
# One image recipe for every backend module (they are independent Maven projects).
#   docker build -f backend/Dockerfile --build-arg MODULE=api-gateway -t npv/api-gateway:<rev> backend
# Secrets are never baked in: the deployment mounts a Spring config tree at runtime.
ARG MAVEN_IMAGE=maven:3.9-eclipse-temurin-21
ARG RUNTIME_IMAGE=eclipse-temurin:21-jre

FROM ${MAVEN_IMAGE} AS build
ARG MODULE
WORKDIR /src
COPY ${MODULE}/pom.xml ./pom.xml
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline || true
COPY ${MODULE}/src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package \
 && find target -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' ! -name '*.original' -exec cp {} /app.jar \; \
 && test -s /app.jar

FROM ${RUNTIME_IMAGE}
ARG MODULE
LABEL org.opencontainers.image.title="npv/${MODULE}" org.opencontainers.image.source="https://github.com/Temire/npv"
RUN groupadd -g 10001 npv && useradd -u 10001 -g npv -M -s /usr/sbin/nologin npv \
 && mkdir -p /var/lib/npv/cdn && chown -R npv:npv /var/lib/npv
COPY --from=build /app.jar /opt/npv/app.jar
USER 10001:10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "/opt/npv/app.jar"]
