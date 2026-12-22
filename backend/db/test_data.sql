-- 開発用のテストデータ（管理者のタスク5件）
-- 管理者はアプリの起動時に作られる（AdminInitializer）ので、先に一度アプリを起動しておくこと
-- taskapp ユーザーで taskapp データベースに接続して実行する。何度実行しても同じ状態になる

-- 管理者のタスクを全部消す（ユーザーは消さない）
DELETE FROM tasks
WHERE user_id = (SELECT id FROM users WHERE email = 'admin@example.com');

-- タスク5件。作成日時をずらして、新しい順に並べたときの順番がわかるようにする
INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, 'メールの返信', TRUE, CURRENT_TIMESTAMP - INTERVAL '5' HOUR, CURRENT_TIMESTAMP - INTERVAL '5' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '牛乳と卵を買う', FALSE, CURRENT_TIMESTAMP - INTERVAL '4' HOUR, CURRENT_TIMESTAMP - INTERVAL '4' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '企画書のドラフトを書く', FALSE, CURRENT_TIMESTAMP - INTERVAL '3' HOUR, CURRENT_TIMESTAMP - INTERVAL '3' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '歯医者の予約をする', TRUE, CURRENT_TIMESTAMP - INTERVAL '2' HOUR, CURRENT_TIMESTAMP - INTERVAL '2' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, 'Spring Boot の API を作る', FALSE, CURRENT_TIMESTAMP - INTERVAL '1' HOUR, CURRENT_TIMESTAMP - INTERVAL '1' HOUR
FROM users WHERE email = 'admin@example.com';

-- 確定する（これがないと、他の接続からはデータが見えない）
COMMIT;
