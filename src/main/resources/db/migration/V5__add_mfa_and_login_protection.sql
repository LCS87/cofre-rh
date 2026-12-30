ALTER TABLE user_accounts
    ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mfa_secret VARCHAR(128) NULL,
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN locked_until TIMESTAMP NULL;

CREATE INDEX idx_user_accounts_locked_until ON user_accounts(locked_until);
