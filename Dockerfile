# The jar is already built and tested by Jenkins: this image only runs it.
FROM eclipse-temurin:21-jre-alpine

# APP_VERSION is shown by /version, so the smoke test can check what is really deployed.
ARG APP_VERSION=dev
ENV APP_VERSION=${APP_VERSION} PORT=8080

WORKDIR /app
COPY target/library-desk.jar app.jar

# The app does not need root.
RUN adduser -D -H app
USER app

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/health | grep -qx OK || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
