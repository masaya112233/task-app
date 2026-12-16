-- 開発用のテストデータ（管理者ユーザー1人と、そのタスク5件）
-- taskapp ユーザーで FREEPDB1 に接続して実行する。何度実行しても同じ状態になる

-- 前回入れたテストデータを消す（ON DELETE CASCADE で、このユーザーのタスクも一緒に消える）
DELETE FROM users WHERE email = 'admin@example.com';

-- 管理者ユーザー
-- password_hash は仮の値。この値ではログインできない
-- （本物のハッシュは、ログイン機能を作るときに設定する）
INSERT INTO users (email, password_hash, role)
VALUES ('admin@example.com', 'dummy-hash', 'ADMIN');

-- タスク5件。作成日時をずらして、新しい順に並べたときの順番がわかるようにする
INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, 'メールの返信', TRUE, SYSTIMESTAMP - INTERVAL '5' HOUR, SYSTIMESTAMP - INTERVAL '5' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '牛乳と卵を買う', FALSE, SYSTIMESTAMP - INTERVAL '4' HOUR, SYSTIMESTAMP - INTERVAL '4' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '企画書のドラフトを書く', FALSE, SYSTIMESTAMP - INTERVAL '3' HOUR, SYSTIMESTAMP - INTERVAL '3' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, '歯医者の予約をする', TRUE, SYSTIMESTAMP - INTERVAL '2' HOUR, SYSTIMESTAMP - INTERVAL '2' HOUR
FROM users WHERE email = 'admin@example.com';

INSERT INTO tasks (user_id, title, done, created_at, updated_at)
SELECT id, 'Spring Boot の API を作る', FALSE, SYSTIMESTAMP - INTERVAL '1' HOUR, SYSTIMESTAMP - INTERVAL '1' HOUR
FROM users WHERE email = 'admin@example.com';

-- 確定する（これがないと、他の接続からはデータが見えない）
COMMIT;
