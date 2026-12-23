# ---- ビルド用 ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# pom.xml が変わらない限り、ライブラリのダウンロードはキャッシュが使われる
COPY mvnw pom.xml ./
COPY .mvn .mvn
# mvnw に実行の許可が付いていないため、sh 経由で実行する
RUN sh mvnw dependency:go-offline

COPY src src
# DB につなぐテストがあり、ビルド中は DB がないため、テストは省く
RUN sh mvnw package -DskipTests

# ---- 実行用 ----
FROM eclipse-temurin:25-jre
WORKDIR /app

# root ではない専用ユーザー
RUN useradd --system --no-create-home --shell /usr/sbin/nologin appuser

COPY --from=build /app/target/*.jar app.jar

USER appuser
ENTRYPOINT ["java", "-jar", "app.jar"]