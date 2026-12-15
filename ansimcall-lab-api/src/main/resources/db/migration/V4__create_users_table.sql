CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255),
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'user',
    login_type VARCHAR(30) NOT NULL DEFAULT 'email',
    phone VARCHAR(30),
    address VARCHAR(500),
    image VARCHAR(1000),
    provider_account_id VARCHAR(255),
    extra_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_users_email_login_type ON users (email, login_type);
CREATE INDEX idx_users_name ON users (name);
CREATE INDEX idx_users_phone ON users (phone);
CREATE INDEX idx_users_provider_account_id ON users (provider_account_id);
