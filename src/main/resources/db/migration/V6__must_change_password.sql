-- Accounts created by an admin get a generated password by email: they must replace it at first login.
-- Existing accounts are not forced (DEFAULT FALSE).
ALTER TABLE user_entity
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
