CREATE TABLE refresh_tokens (
    id                   BIGSERIAL PRIMARY KEY,
    user_account_id      BIGINT      NOT NULL REFERENCES user_accounts(id) ON DELETE CASCADE,
    token_hash           VARCHAR(64) NOT NULL UNIQUE,
    expires_at           TIMESTAMP   NOT NULL,
    created_at           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at           TIMESTAMP   NULL,
    replaced_by_token_id BIGINT      NULL REFERENCES refresh_tokens(id),
    revoke_reason        VARCHAR(40) NULL
);

CREATE INDEX idx_refresh_tokens_user_account_id ON refresh_tokens(user_account_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);
