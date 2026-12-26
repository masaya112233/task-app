# タスク管理アプリ バックエンド（Nablarch 版）

[タスク管理アプリ](../README.md)のバックエンドを、Java のフレームワーク Nablarch で作り直したものです。
Spring Boot 版（[`backend/`](../backend)）と同じ API を持ち、同じ画面（[`frontend/`](../frontend)）から使えます。

## 作った目的

次の2つを学ぶために作りました。

- **認証の仕組み**：Spring Boot 版では Spring Security に任せていた部分も自分で作り、より深く理解する
- **Nablarch での API 開発**：Nablarch を使った API サーバーの作り方を経験する

## Spring Boot 版との関係

API の URL・JSON の形・Cookie の名前は、Spring Boot 版と同じです。そのため、画面のコードを変えずに、つなぐ先だけを切り替えられます。

中の作りは、次のように違います。

| | Spring Boot 版 | Nablarch 版 |
| --- | --- | --- |
| Java | 25 | 21 |
| 開発時のポート | 8080 | 9080 |
| データベース名 | `taskapp` | `taskapp_nablarch` |
| テーブルの作成 | Flyway が起動時に実行 | SQL ファイルを実行（Docker Compose では最初の起動時に自動、開発時は手で実行） |
| データベースの読み書き | Spring Data JPA | ユニバーサル DAO と SQL ファイル |
| ログインと CSRF の確認 | Spring Security | 自作のハンドラと [`token-lib/`](../token-lib) |
| 準備データを使うテスト | Java で書く | Excel に書く |
| CI | 対応 | 対応 |
| Docker Compose | 対応 | 対応 |

## 使用技術

| 分類 | 技術 |
| --- | --- |
| 言語 | Java 21 |
| フレームワーク | Nablarch 6u3（RESTful ウェブサービス） |
| サーバー | Tomcat 10.1（Docker Compose）、Jetty 12（開発用） |
| 認証 | JWT（java-jwt）、リフレッシュトークン、BCrypt（spring-security-crypto） |
| データベース | PostgreSQL 17 |
| テスト | JUnit 5、Nablarch テスティングフレームワーク |
| ビルド | Maven |

## API の一覧

| メソッドと URL | すること | 必要な権限 |
| --- | --- | --- |
| `GET /api/auth/csrf` | CSRF トークンを受け取る | なし |
| `POST /api/auth/login` | ログインする | なし |
| `POST /api/auth/refresh` | リフレッシュトークンで、ログインの期限を延ばす | なし |
| `POST /api/auth/logout` | ログアウトする | なし |
| `GET /api/auth/me` | ログイン中のユーザーの情報を返す | ログイン |
| `GET /api/tasks` | 自分のタスクの一覧を返す | ログイン |
| `POST /api/tasks` | タスクを追加する | ログイン |
| `PUT /api/tasks/{id}` | 自分のタスクを編集する | ログイン |
| `DELETE /api/tasks/{id}` | 自分のタスクを削除する | ログイン |
| `PUT /api/users/me/password` | 自分のパスワードを変更する | ログイン |
| `POST /api/users` | ユーザーを追加する | 管理者 |

- `GET` 以外のリクエストには、CSRF トークンも必要です（`XSRF-TOKEN` Cookie と同じ値を、`X-XSRF-TOKEN` ヘッダーに入れる）。
- エラーのときは、`{"message":"…"}` の形で理由を返します。

## 工夫した点

### トークンの処理を自作ライブラリに分ける（token-lib）

アクセストークン（JWT）・リフレッシュトークン・CSRF トークンの仕組みと、ライブラリの作り方を学ぶために、トークンの処理を `token-lib` に分けました。

- JWT の作成と確認、ランダムなトークンの作成、ハッシュ化、CSRF トークンの比較をまとめています。
- Nablarch・データベース・Cookie に関わる処理は入れていないので、ほかの Java のアプリでも使えます。
- JWT の署名のように、間違えると危険な部分は自作せず、実績のあるライブラリ（java-jwt）を使っています。

### 安全に使えるログイン

認証を深く学ぶため、リクエストを確認する処理を、Nablarch のハンドラ（API の前後に動く共通の処理）として自分で作りました。

- **ログインの確認**：ログインが不要な API だけを一覧に書き、それ以外はすべて確認します。書き忘れても、誰でも使える状態にはなりません。
- **リフレッシュトークン**：一度しか使えず、同じトークンが同時に届いても、成功するのは1回だけです。データベースにはハッシュ値だけを保存しています。
- **CSRF 対策**：データを変更するリクエストでは、Cookie とヘッダーのトークンが同じかを確認します。
- **パスワードの変更**：変更すると、ほかの端末ではログイン状態を更新できなくなり、ログインし直しになります。

### Excel を使ったテスト

Nablarch のテスト機能では、データベースの準備データや期待する結果を Excel に書けます。
Excel を使うテストでも、AI ツール（Claude Code）で問題なく作成・実行できるかを確かめました。

- 実際に API を呼び出し、レスポンスとデータベースの中身の両方を確認しています。
- 毎回変わる値（トークンやパスワードのハッシュ値など）は Excel に書けないため、Java のコードで確認しています。

## フォルダ構成

```text
task-app/
├── compose.nablarch.yaml            # 画面・API・DB をまとめて起動する設定
├── token-lib/                       # トークンを扱う自作ライブラリ（JWT、ランダムな値、ハッシュ値、CSRF）
└── backend-nablarch/                # API（Nablarch）
    ├── Dockerfile                   # API のイメージを作る設定
    ├── docker/context.xml           # Tomcat に登録するデータベースの接続先
    ├── db/
    │   ├── ddl/postgresql/          # テーブルを作る SQL・消す SQL
    │   └── data/postgresql/         # 開発用のテストデータ
    └── src/
        ├── env/                     # 環境ごとの設定（dev：開発、prod：本番）
        ├── main/
        │   ├── java/com/example/
        │   │   ├── auth/            # 認証、アクセス制限
        │   │   ├── tasks/           # タスクの API
        │   │   ├── users/           # ユーザーの API、最初の管理者の作成
        │   │   └── common/          # エラー処理の共通部分
        │   └── resources/
        │       ├── com/example/     # データベースから探すときの SQL
        │       ├── common.properties                 # 共通の設定（トークンの期限など）
        │       └── rest-component-configuration.xml  # 使う部品とハンドラの並び
        └── test/                    # テスト（Java と Excel）
```

## 動かし方

Docker だけで、画面・API・データベースをまとめて起動できます。

### 1. 環境変数の設定

Spring Boot 版と同じ `backend/.env` を使います。まだなければ、[アプリ全体の README](../README.md#1-環境変数の設定) を見て作ってください。

### 2. 起動

`task-app` フォルダで実行します。

```bash
docker compose -f compose.nablarch.yaml --env-file backend/.env up -d --build
```

http://localhost:3000 を開き、`.env` に設定した管理者のメールアドレスとパスワードでログインします。
初回の起動時に、テーブルと管理者のユーザーが自動で作られます。

Spring Boot 版の Docker Compose も同じ 3000 番のポートを使うため、同時には起動できません。
切り替えるときは、先にログアウトし、起動中のほうを停止してください。

### 3. 停止

```bash
docker compose -f compose.nablarch.yaml --env-file backend/.env down
```

データは残ります。データも消す場合は、最後に `-v` を付けます。

## 開発用の起動方法

コードの変更をすぐに確認できるように、データベースだけを Docker で動かし、バックエンドとフロントエンドは直接起動します。

### 必要なもの

- Java 21（環境変数 `JAVA_HOME` に設定しておく）
- Node.js（画面の起動に使用。バージョンは[アプリ全体の README](../README.md#開発用の起動方法) を参照）
- Docker（PostgreSQL の起動に使用）

Maven は、付属の Maven Wrapper（`mvnw`）が自動で用意するため、インストールは不要です。

### 1. データベースの準備

Spring Boot 版と同じ PostgreSQL のコンテナ（`postgres-taskapp`）の中に、Nablarch 版用のデータベースを作ります。
コンテナがまだなければ、先に[アプリ全体の README](../README.md) の「環境変数の設定」と「データベースの起動」を行ってください。

`task-app` フォルダで実行します（最初の1回だけ）。

```bash
docker cp backend-nablarch/db/ddl/postgresql/create.sql postgres-taskapp:/tmp/create.sql
docker exec postgres-taskapp createdb -U taskapp taskapp_nablarch
docker exec postgres-taskapp psql -U taskapp -d taskapp_nablarch -v ON_ERROR_STOP=1 -f /tmp/create.sql
```

### 2. token-lib のインストール

自作ライブラリを、このパソコンの Maven の保管場所に入れます。最初の1回と、`token-lib` を変更したときに必要です。

Windows（PowerShell）：

```powershell
cd token-lib
.\mvnw.cmd install
cd ..
```

Mac / Linux：

```bash
cd token-lib
sh mvnw install
cd ..
```

### 3. 環境変数の設定

| キー | 説明 |
| --- | --- |
| `NABLARCH_DB_PASSWORD` | データベースのパスワード |
| `JWT_SECRET` | JWT の署名に使う秘密鍵（32バイト以上のランダムな値を Base64 にしたもの） |
| `ADMIN_EMAIL` | 最初に作られる管理者のメールアドレス |
| `ADMIN_PASSWORD` | 最初に作られる管理者のパスワード |

Spring Boot 版の `backend/.env` があれば、次のコマンドで同じ値を設定できます。設定はターミナルを閉じると消えるので、開くたびに実行します。

Windows（PowerShell）：

```powershell
cd backend-nablarch
Get-Content ..\backend\.env | Where-Object { $_ -match '=' } | ForEach-Object {
    $key, $value = $_ -split '=', 2
    Set-Item "env:$key" $value
}
$env:NABLARCH_DB_PASSWORD = $env:DB_PASSWORD
```

Mac / Linux：

```bash
cd backend-nablarch
set -a
. ../backend/.env
set +a
export NABLARCH_DB_PASSWORD="$DB_PASSWORD"
```

### 4. バックエンドの起動

環境変数を設定したターミナルで実行します。初回の起動時に、管理者のユーザーが自動で作られます。

Windows（PowerShell）：

```powershell
.\mvnw.cmd jetty:run
```

Mac / Linux：

```bash
sh mvnw jetty:run
```

http://localhost:9080/api/tasks を開き、`{"message":"ログインしていません"}` と表示されれば起動しています。

### 5. 画面の起動

バックエンドを起動したまま、別のターミナルで実行します。

```bash
cd frontend
npm install
npm run dev:nablarch
```

http://localhost:5173 を開き、管理者のメールアドレスとパスワードでログインします。

Spring Boot 版（`npm run dev`）と切り替えるときは、先にログアウトしてください。データベースが別なので、ログインしたまま切り替えると、別のユーザーとして表示されることがあります。

## テストの実行

### backend-nablarch

テストはデータを消して入れ直すため、専用のデータベースを使います。`task-app` フォルダで作ります（最初の1回だけ）。

```bash
docker cp backend-nablarch/db/ddl/postgresql/create.sql postgres-taskapp:/tmp/create.sql
docker exec postgres-taskapp createdb -U taskapp taskapp_nablarch_test
docker exec postgres-taskapp psql -U taskapp -d taskapp_nablarch_test -v ON_ERROR_STOP=1 -f /tmp/create.sql
docker exec postgres-taskapp psql -U taskapp -d taskapp_nablarch_test -c "ALTER SEQUENCE users_id_seq RESTART WITH 1000000" -c "ALTER SEQUENCE tasks_id_seq RESTART WITH 1000000"
```

最後のコマンドは、データベースが自動で付ける ID を 1000000 から始めるためのものです。Excel の準備データでは ID を `101` のように決めているため、離しておかないと、テストを繰り返すうちに同じ ID になって失敗します。

「開発用の起動方法」の2と3を済ませたターミナルで、`backend-nablarch` フォルダから実行します。

Windows（PowerShell）：

```powershell
.\mvnw.cmd test
```

Mac / Linux：

```bash
sh mvnw test
```

### token-lib

データベースがなくても、`token-lib` フォルダで同じコマンドを使って実行できます。

## 今後の予定

未定です。
