INSERT INTO users (email, password_hash, role, created_at, updated_at) VALUES
  ('user1@example.com', 'dummy', 'USER', now(), now()),
  ('user2@example.com', 'dummy', 'USER', now(), now());
INSERT INTO tasks (user_id, title, done, created_at, updated_at) VALUES
  (1, '牛乳を買う', false, now() - interval '2 hours', now()),
  (1, 'レポートを書く', true, now() - interval '1 hour', now()),
  (2, 'ほかの人のタスク', false, now(), now());