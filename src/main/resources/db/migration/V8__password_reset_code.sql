-- "Forgot password": a 6-digit code sent by email. Only its hash is stored; it expires, and wrong tries are counted.
ALTER TABLE user_entity
    ADD COLUMN reset_code_hash VARCHAR(100) NULL,
    ADD COLUMN reset_code_expires_at DATETIME(6) NULL,
    ADD COLUMN reset_code_attempts INT NOT NULL DEFAULT 0;
