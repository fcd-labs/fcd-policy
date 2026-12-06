# Build context: the repository root (the schema in contracts/ and the basis are part of the build and tests).
FROM maven:3.10.0-eclipse-temurin-27-alpine@sha256:54fd3b7b7032df11882c13099c99bbd39fccd65256221d5468fc3d04f6b7d949 AS build
ARG APP_VERSION=0.0.0-dev
# Same layout as the repository: the pom reads ../../contracts and ../../basis.
WORKDIR /work/policy/backend
COPY policy/backend/pom.xml .
RUN mvn -B -q -Daether.connector.http.retryHandler.count=5 dependency:go-offline
COPY contracts /work/contracts
COPY basis /work/basis
COPY policy/backend/src ./src
# Unit tests (step Unittests) run in 'package'. Reports are kept; the result is checked in the
# 'checked' stage, so the image is only made when all tests pass.
RUN mvn -B -Daether.connector.http.retryHandler.count=5 package -Drevision=${APP_VERSION} -Dmaven.test.failure.ignore=true

# Test reports only: exported by the pipeline (docker build --target test-reports --output ...).
FROM scratch AS test-reports
COPY --from=build /work/policy/backend/target/surefire-reports/ /

FROM build AS checked
RUN ls target/surefire-reports/TEST-*.xml >/dev/null && ! grep -qE '<(failure|error)[ >]' target/surefire-reports/TEST-*.xml

FROM eclipse-temurin:21-jre-alpine@sha256:ac05c3c42b7c2f1a52c9bd52f01041fa1958231b15ebeae7420429cbc5baf474
# Apply Alpine security fixes released after the base image was built. Minimum versions: CVE-2026-140044
# (busybox, ssl_client) and CVE-2026-107494, CVE-2026-124709 (openssl); they also make a cached layer rebuild.
RUN apk upgrade --no-cache \
 && apk add --no-cache 'busybox>=1.37.0-r32' 'ssl_client>=1.37.0-r32' \
    'libssl3>=3.5.10-r0' 'libcrypto3>=3.5.10-r0' 'openssl>=3.5.10-r0'
WORKDIR /app
COPY --from=checked /work/policy/backend/target/app.jar /app/app.jar
# The basis is a mounted directory (/data/basis), writable for the unprivileged user (also a new volume).
RUN mkdir -p /data/basis && chown 10001:10001 /data/basis
# Run as an unprivileged user, not root.
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
