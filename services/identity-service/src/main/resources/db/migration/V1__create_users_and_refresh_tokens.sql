-- identity-service · V1: tài khoản người dùng và phiên đăng nhập (refresh token)
-- Tài liệu dự án, mục 6.1 (identity_db)

CREATE TABLE users (
    id              BIGINT          PRIMARY KEY,        -- Snowflake ID, do ứng dụng sinh
    email           VARCHAR(255)    NOT NULL,
    password_hash   VARCHAR(100)    NOT NULL,           -- BCrypt (60 ký tự), để dư cho thuật toán khác
    full_name       VARCHAR(100)    NOT NULL,
    phone           VARCHAR(15),
    avatar_url      VARCHAR(500),
    id_card_number  VARCHAR(20),                        -- CCCD, GPLX hoặc hộ chiếu, dùng khi lập hợp đồng
    role            VARCHAR(20)     NOT NULL,
    status          VARCHAR(20)     NOT NULL DEFAULT 'UNVERIFIED',
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT now(),

    CONSTRAINT ck_users_role   CHECK (role   IN ('TENANT', 'LANDLORD', 'ADMIN')),
    CONSTRAINT ck_users_status CHECK (status IN ('UNVERIFIED', 'ACTIVE', 'LOCKED')),
    -- Email luôn lưu chữ thường (ứng dụng chuẩn hóa trước khi lưu), nên UNIQUE thường là đủ
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT uk_users_email UNIQUE (email)
);

-- Trang quản lý tài khoản của Admin lọc theo vai trò và trạng thái
CREATE INDEX idx_users_role_status ON users (role, status);

CREATE TABLE refresh_tokens (
    id          BIGINT          PRIMARY KEY,            -- Snowflake ID, do ứng dụng sinh
    user_id     BIGINT          NOT NULL,
    token_hash  VARCHAR(64)     NOT NULL,               -- SHA-256 (hex) của refresh token, không lưu token gốc
    expires_at  TIMESTAMPTZ     NOT NULL,
    revoked     BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT now(),

    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash)
);

-- Thu hồi mọi phiên của một người dùng (đăng xuất mọi nơi, khóa tài khoản)
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
-- Dọn token đã hết hạn
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);