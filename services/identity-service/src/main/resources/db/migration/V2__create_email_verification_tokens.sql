-- identity-service · V2: token xác thực email (FC-01)

CREATE TABLE email_verification_tokens (
    id          BIGINT          PRIMARY KEY,            -- Snowflake ID, do ứng dụng sinh
    user_id     BIGINT          NOT NULL,
    token_hash  VARCHAR(64)     NOT NULL,               -- SHA-256 (hex) của token gửi qua email, không lưu token gốc
    expires_at  TIMESTAMPTZ     NOT NULL,
    used_at     TIMESTAMPTZ,                            -- NULL = chưa dùng
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT now(),

    CONSTRAINT fk_email_verification_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_email_verification_tokens_token_hash UNIQUE (token_hash)
);

-- Tìm token mới nhất của một người dùng (gửi lại email, vô hiệu token cũ)
CREATE INDEX idx_email_verification_tokens_user_id ON email_verification_tokens (user_id, created_at DESC);