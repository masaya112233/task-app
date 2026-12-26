# --- 1. ビルド用 ---
FROM eclipse-temurin:21-jdk AS build

# backend-nablarch が使うので、先にインストールする
WORKDIR /build/token-lib
COPY token-lib ./
RUN sh mvnw -B install -DskipTests

WORKDIR /build/backend-nablarch
COPY backend-nablarch ./
RUN sh mvnw -B package -P prod -DskipTests
# DB への接続は Tomcat が作るので、ドライバーは Tomcat に渡す
RUN sh mvnw -B dependency:copy -Dartifact=org.postgresql:postgresql:42.7.14 -DoutputDirectory=target/jdbc

# --- 2. 実行用 ---
FROM tomcat:10.1-jre21-temurin

# 管理者（root）ではなく、権限の少ないユーザーで動かす
RUN useradd --system --no-create-home --shell /usr/sbin/nologin appuser \
    && mkdir /app /var/nablarch \
    && chown appuser /app /var/nablarch logs temp work

COPY --from=build /build/backend-nablarch/target/jdbc/*.jar lib/
# WAR のままだと Nablarch が API のクラスを見つけられないので、展開済みのフォルダを置く
COPY --from=build /build/backend-nablarch/target/backend-nablarch-0.1.0 webapps/ROOT
COPY backend-nablarch/docker/context.xml conf/Catalina/localhost/ROOT.xml

# context.xml の ${...} を環境変数に置き換える
ENV CATALINA_OPTS="-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource"

# ログ（app.log など）は、今いるフォルダに出力される
WORKDIR /app
USER appuser