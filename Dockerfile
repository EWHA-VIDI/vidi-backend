FROM eclipse-temurin:21-jre
WORKDIR /app
# RDS 서버 인증서를 검증(sslMode=VERIFY_IDENTITY)하도록 서울 리전 RDS 루트 CA를 Java 신뢰 목록에 넣는다.
# keytool은 PEM 묶음에서 첫 인증서만 읽어서 하나씩 나눠 넣는다.
COPY docker/rds-ca/ap-northeast-2-bundle.pem /tmp/rds-ca.pem
RUN awk '/BEGIN CERTIFICATE/ { n++ } { print > ("/tmp/rds-ca-" n ".pem") }' /tmp/rds-ca.pem \
    && for f in /tmp/rds-ca-*.pem; do \
         keytool -importcert -noprompt -cacerts -storepass changeit -alias "$(basename "$f" .pem)" -file "$f" || exit 1; \
       done \
    && test "$(keytool -list -cacerts -storepass changeit | grep -c '^rds-ca-')" -eq 3 \
    && rm -f /tmp/rds-ca*.pem
COPY --chown=10001:10001 build/libs/vidi-backend.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=UTC", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
