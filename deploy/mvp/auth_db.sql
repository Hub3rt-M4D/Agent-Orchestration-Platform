-- Schema: auth_db  (auth-service)
-- \c auth_db

CREATE TABLE IF NOT EXISTS auth_users (
    id              UUID          PRIMARY KEY,
    email           VARCHAR(255)  NOT NULL UNIQUE,
    display_name    VARCHAR(120)  NOT NULL,
    password_hash   VARCHAR(255)  NOT NULL,
    role_code       VARCHAR(40)   NOT NULL,
    department_code VARCHAR(80),
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS auth_user_authorities (
    user_id         UUID          NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    authority_code  VARCHAR(120)  NOT NULL,
    PRIMARY KEY (user_id, authority_code)
);

CREATE TABLE IF NOT EXISTS auth_refresh_tokens (
    id               UUID          PRIMARY KEY,
    user_id          UUID          NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    token_hash       VARCHAR(128)  NOT NULL UNIQUE,
    issued_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at       TIMESTAMP     NOT NULL,
    revoked_at       TIMESTAMP,
    replaced_by_hash VARCHAR(128)
);

CREATE INDEX IF NOT EXISTS idx_auth_users_role_code     ON auth_users (role_code);
CREATE INDEX IF NOT EXISTS idx_auth_users_active        ON auth_users (active);
CREATE INDEX IF NOT EXISTS idx_auth_user_authorities_user_id ON auth_user_authorities (user_id);
CREATE INDEX IF NOT EXISTS idx_auth_refresh_tokens_user_id   ON auth_refresh_tokens (user_id);
CREATE INDEX IF NOT EXISTS idx_auth_refresh_tokens_expires_at ON auth_refresh_tokens (expires_at);
