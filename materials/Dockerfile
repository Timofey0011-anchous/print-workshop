FROM scratch AS libraries
ADD --checksum=sha256:dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0 https://repo.maven.apache.org/maven2/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar /lib/gson.jar

FROM eclipse-temurin:21-jdk-alpine AS runtime
RUN jlink --add-modules java.net.http,jdk.httpserver,java.sql,jdk.unsupported \
    --strip-debug --no-man-pages --no-header-files --output /runtime && \
    cp -L /usr/lib/libstdc++.so.6 /usr/lib/libgcc_s.so.1 /runtime/lib/

FROM eclipse-temurin:21-jdk-alpine AS build
RUN --mount=type=bind,target=/src --mount=from=libraries,source=/lib,target=/deps \
    mkdir -p /app/classes /app/lib && cp /deps/*.jar /app/lib/ && \
    chmod 644 /app/lib/*.jar && \
    javac -encoding UTF-8 -cp '/app/lib/*' -d /app/classes /src/common/Api.java /src/materials/*.java

FROM alpine:3.23
COPY --from=runtime /runtime /runtime
ENV LD_LIBRARY_PATH=/runtime/lib
COPY --from=build /app /app
USER 10001:10001
ENTRYPOINT ["/runtime/bin/java", "-cp", "/app/classes:/app/lib/*", "Materials"]
