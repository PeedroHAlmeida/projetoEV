# ==============================================================================
# Projeto EV (CSMS SteVe) — Kubernetes Multi-stage Dockerfile (D-02)
# Sem credenciais em ARG/build-args; todos os segredos vêm de Kubernetes Secrets.
# ==============================================================================

FROM eclipse-temurin:25-jdk-noble AS builder

ENV LANG=C.UTF-8 LC_ALL=C.UTF-8 DEBIAN_FRONTEND=noninteractive

RUN apt-get update \
    && apt-get install -y --no-install-recommends mysql-server \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw \
    && chmod +x mvnw \
    && ./mvnw -B -Pkubernetes,mysql dependency:go-offline || true

COPY src src
COPY LICENSE-HEADER.txt checkstyle.xml maven-pmd-plugin-default.xml ./

RUN set -eux; \
    mkdir -p /run/mysqld; \
    chown -R mysql:mysql /run/mysqld /var/lib/mysql; \
    mysqld --user=mysql --daemonize --default-time-zone=+00:00 --skip-networking=0 --bind-address=127.0.0.1 --port=3306; \
    until mysqladmin ping -h 127.0.0.1 --silent; do sleep 1; done; \
    mysql -u root -e "CREATE DATABASE projetoev_build CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE USER 'build_user'@'127.0.0.1' IDENTIFIED BY 'build_only_ephemeral'; GRANT ALL PRIVILEGES ON projetoev_build.* TO 'build_user'@'127.0.0.1'; FLUSH PRIVILEGES;"; \
    ./mvnw -B -Pkubernetes,mysql \
      -DbuildDbUrl="jdbc:mysql://127.0.0.1:3306/projetoev_build?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
      -DbuildDbSchema="projetoev_build" \
      -DbuildDbUser="build_user" \
      -DbuildDbPassword="build_only_ephemeral" \
      clean package; \
    mysqladmin -u root shutdown; \
    rm -rf /var/lib/mysql/*

FROM eclipse-temurin:25-jre-noble AS runtime

ENV LANG=C.UTF-8 LC_ALL=C.UTF-8

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 1001 steve \
    && useradd --system --uid 1001 --gid steve --home-dir /app --shell /usr/sbin/nologin steve

WORKDIR /app

COPY --from=builder --chown=steve:steve /build/target/steve.war /app/steve.war

USER steve

EXPOSE 8180 8443

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8180/steve/manager/signin >/dev/null || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=80.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/steve.war"]
