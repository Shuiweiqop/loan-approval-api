-- Demo loan officer account. Officers cannot self-register; they are created by migration.
-- Password: officer123 (BCrypt hash). For the public demo only.
INSERT INTO users (email, password, role)
VALUES ('officer@loan-demo.com', '$2a$10$PxGknXWINxksJCEWnrEeXumna3j3cDlrnfmxaEvStRnY8610/g8C2', 'OFFICER');
