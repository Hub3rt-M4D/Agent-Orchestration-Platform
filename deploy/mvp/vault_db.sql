-- Schema: vault_db  (vault-service, también consumido por compile-service)
-- \c vault_db

CREATE TABLE IF NOT EXISTS vault_secrets (
    id              UUID          PRIMARY KEY,
    secret_key      VARCHAR(160)  NOT NULL UNIQUE,
    scope           VARCHAR(120),
    owner_user_id   UUID,
    description     VARCHAR(255),
    encrypted_value TEXT          NOT NULL,
    nonce           VARCHAR(64)   NOT NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_vault_secrets_scope         ON vault_secrets (scope);
CREATE INDEX IF NOT EXISTS idx_vault_secrets_owner_user_id ON vault_secrets (owner_user_id);
