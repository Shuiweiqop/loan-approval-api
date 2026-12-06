-- Demo applicant account used by the "Demo accounts" button on the frontend.
-- Password: demo12345 (BCrypt hash). Skipped if the account already exists,
-- because it was registered by hand on production before this migration was added.
INSERT INTO users (email, password, role)
SELECT 'demo@loan-demo.com', '$2a$10$UZkWT7DQKbeePaVtzwoPHe4RMNliQdn36ZGJg6ItAutCz5bxcMhze', 'APPLICANT'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'demo@loan-demo.com');
