# タスク管理アプリ

[![CI](https://github.com/masaya112233/task-app/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/masaya112233/task-app/actions/workflows/ci.yml)

ログインして、自分のタスクを登録・編集・削除し、完了したかどうかを管理できる Web アプリです。
フロントエンドは React、バックエンドは Spring Boot で作り、パソコンでもスマートフォンでも使えます。

バックエンドを Nablarch で作り直した版もあります。くわしくは [Nablarch 版の README](backend-nablarch/README.md) を参照してください。

## 作った目的

次の3つを学ぶために作りました。

- **Claude Code を使った開発**：使用感と、どのようなことができるのかを知る
- **認証の仕組みとブラウザの仕様**：ログイン機能を自分で作り、Cookie などの動きを理解する
- **デプロイ**：個人の開発で、アプリを公開するまでの流れを経験する（未実施）

## 画面

### タスク画面

| パソコン | スマートフォン |
| --- | --- |
| <img src="docs/images/tasks.png" alt="パソコンで表示したタスク画面" width="600"> | <img src="docs/images/tasks-mobile.png" alt="スマートフォンの幅で表示したタスク画面" width="200"> |

### ログイン画面

<img src="docs/images/login.png" alt="ログイン画面" width="600">

## 主な機能

### タスク

- タスクの追加・編集・削除（削除の前に確認を表示）
- 完了・未完了の切り替え
- 「すべて」「未完了」「完了」での絞り込み
- 表示・操作できるのは自分のタスクだけ

### ログイン・ユーザー

- メールアドレスとパスワードでのログイン、ログアウト
- ログイン状態の自動更新（期限内なら、ログインし直さずに使い続けられる）
- パスワードの変更
- ユーザーの追加（管理者のみ）

## 使用技術

| 分類 | 技術 |
| --- | --- |
| フロントエンド | React 19、TypeScript 7、Vite 8、React Router 8、Tailwind CSS 4 |
| バックエンド | Java 25、Spring Boot 4.2（Spring Web MVC、Spring Data JPA、Spring Security）、Maven |
| 認証 | JWT（HttpOnly Cookie で送受信）、リフレッシュトークン |
| データベース | PostgreSQL 17、Flyway（テーブルの作成） |
| 実行環境 | Docker、Docker Compose、nginx（画面の配信と API への中継） |
| テスト | フロントエンド：Vitest、React Testing Library<br>バックエンド：JUnit、Mockito、Spring Boot Test |
| コードチェック | Oxlint（フロントエンド） |
| CI | GitHub Actions（プッシュするたびに、テストとビルドを自動で実行） |
| 開発支援 | Claude Code（AI コーディングツール） |

## 工夫した点

### 安全に使えるログイン

- **トークンを盗まれにくくする**：JWT は、JavaScript から読めない HttpOnly Cookie に入れています。
- **盗まれたときの被害を小さくする**：JWT の期限を15分と短くし、期限が切れたらリフレッシュトークンで作り直します。リフレッシュトークンは一度しか使えず、データベースにはハッシュ値だけを保存しています。
- **なりすましの操作を防ぐ**：Cookie はブラウザが自動で送るため、データを変更するリクエストでは CSRF トークンも確認しています。
- **権限はバックエンドで確認する**：画面の表示を切り替えるだけでなく、API でも、管理者かどうかや自分のタスクかどうかを確認しています。

### 途切れない操作

- 操作中に JWT の期限が切れても、自動で作り直してリクエストを送り直すため、ログインし直す必要がありません。
- 複数の通信が同時に期限切れになっても、作り直しは1回にまとめています。リフレッシュトークンが一度しか使えず、同時に送ると片方が失敗するためです。

### 変更しやすい構成

- フロントエンドのデータの読み書きは Repository インターフェースにまとめ、画面と通信の処理を分けています。
- テーブルの変更は Flyway の SQL ファイルで管理し、どの環境でも同じテーブルを作れるようにしています。

### 動かしやすく、安全なコンテナ

- ビルド用と実行用のイメージを分け、実行用には動かすのに必要なものだけを入れています。
- 外から直接つなげるのは nginx だけにし、API とデータベースのポートは開けていません。
- バックエンドは root ではない専用のユーザーで動かし、パスワードなどはイメージに入れず、起動時に環境変数で渡しています。

## フォルダ構成

フロントエンド・バックエンドとも、機能ごとにフォルダを分けています。

```text
task-app/
├── .github/workflows/           # CI の設定（GitHub Actions）
├── compose.yaml                 # 画面・API・DB をまとめて起動する設定
├── compose.nablarch.yaml        # 同じ設定の Nablarch 版
├── frontend/                    # 画面（React）
│   └── src/
│       ├── features/
│       │   ├── auth/            # ログイン、ログイン状態の管理
│       │   ├── tasks/           # タスク画面
│       │   ├── settings/        # パスワードの変更、ユーザーの追加
│       │   ├── components/      # ヘッダーなどの共通部品
│       │   └── api/             # API との通信の共通処理
│       └── test/                # テストの共通設定
├── backend/                     # API（Spring Boot）
│   ├── db/                      # 開発用のテストデータ
│   └── src/
│       ├── main/
│       │   ├── java/com/example/backend/
│       │   │   ├── auth/        # 認証、アクセス制限
│       │   │   ├── tasks/       # タスクの API
│       │   │   ├── users/       # ユーザーの API
│       │   │   └── common/      # エラー処理の共通部分
│       │   └── resources/
│       │       └── db/migration/  # テーブルを作る SQL（Flyway）
│       └── test/                # テスト
├── backend-nablarch/            # API（Nablarch 版）
└── token-lib/                   # Nablarch 版で使う自作ライブラリ
```

## 動かし方

Docker だけで、画面・API・データベースをまとめて起動できます。

### 1. 環境変数の設定

`backend/.env` を作り、次の値を `キー=値` の形で1行ずつ書きます。このファイルは Git の管理対象外です。

| キー | 説明 |
| --- | --- |
| `DB_USERNAME` | データベースのユーザー名（`taskapp` とする） |
| `DB_PASSWORD` | データベースのパスワード（好きな値を英数字で決める） |
| `ADMIN_EMAIL` | 最初に作られる管理者のメールアドレス |
| `ADMIN_PASSWORD` | 最初に作られる管理者のパスワード（英数字で決める） |
| `JWT_SECRET` | JWT の署名に使う秘密鍵（32バイト以上のランダムな値を Base64 にしたもの） |

`JWT_SECRET` の値は、次のコマンドで作れます（Windows では Git Bash や WSL で実行）。

```bash
openssl rand -base64 32
```

### 2. 起動

```bash
docker compose --env-file backend/.env up -d --build
```

http://localhost:3000 を開き、`.env` に設定した管理者のメールアドレスとパスワードでログインします。
初回の起動時に、テーブルと管理者のユーザーが自動で作られます。

### 3. 停止

```bash
docker compose --env-file backend/.env down
```

データは残ります。データも消す場合は、最後に `-v` を付けます。

## 開発用の起動方法

コードの変更をすぐに確認できるように、データベースだけを Docker で動かし、バックエンドとフロントエンドは直接起動します。
`backend/.env` は、「動かし方」の1と同じものを使います。

### 必要なもの

- Java 25
- Node.js 26（22.22.2 以降の 22 系、24.15 以降の 24 系でも可）
- Docker（PostgreSQL の起動に使用）

Maven は、付属の Maven Wrapper（`mvnw`）が自動で用意するため、インストールは不要です。

### 1. データベースの起動

`<DBのパスワード>` は、`.env` の `DB_PASSWORD` と同じ値に置き換えてください。

```bash
docker run -d --name postgres-taskapp -e POSTGRES_USER=taskapp -e POSTGRES_PASSWORD=<DBのパスワード> -e POSTGRES_DB=taskapp -p 127.0.0.1:5432:5432 -v taskapp-data:/var/lib/postgresql/data postgres:17
```

2回目からは、次のコマンドで起動します。

```bash
docker start postgres-taskapp
```

### 2. バックエンドの起動

Windows（PowerShell）：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Mac / Linux：

```bash
cd backend
sh mvnw spring-boot:run
```

### 3. フロントエンドの起動

バックエンドを起動したまま、別のターミナルで実行します。

```bash
cd frontend
npm install
npm run dev
```

http://localhost:5173 を開きます。

## テストの実行

### バックエンド

データベースを使うテストがあるため、先に `backend/.env` を作り、「開発用の起動方法」の1でデータベースを起動しておきます。

Windows（PowerShell）：

```powershell
cd backend
.\mvnw.cmd test
```

Mac / Linux：

```bash
cd backend
sh mvnw test
```

### フロントエンド

データベースやバックエンドを起動しなくても実行できます。

```bash
cd frontend
npm install
npm run test
```

## 今後の予定

未定です。
