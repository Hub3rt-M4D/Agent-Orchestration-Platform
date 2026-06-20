-- Schema: mcp_registry_db  (mcp-registry-service)
-- \c mcp_registry_db

CREATE TABLE IF NOT EXISTS mcp_servers (
    id                UUID          PRIMARY KEY,
    name              VARCHAR(120)  NOT NULL UNIQUE,
    description       VARCHAR(500),
    transport_type    VARCHAR(20)   NOT NULL,
    url               VARCHAR(500),
    command           VARCHAR(255),
    args              TEXT,
    auth_header_name  VARCHAR(120),
    auth_secret_key   VARCHAR(160),
    status            VARCHAR(10)   NOT NULL,
    created_by        UUID,
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT mcp_servers_transport_check CHECK (transport_type IN ('SSE', 'STDIO', 'STREAMABLE_HTTP')),
    CONSTRAINT mcp_servers_status_check    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_mcp_servers_status     ON mcp_servers (status);
CREATE INDEX IF NOT EXISTS idx_mcp_servers_created_by ON mcp_servers (created_by);
