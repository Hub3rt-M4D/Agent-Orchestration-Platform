-- Schema: workflow_db  (workflow-service)
-- \c workflow_db

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS workflows (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    proyecto_id      UUID,
    agente_id        UUID,
    creado_por       UUID,
    nombre           VARCHAR(180)  NOT NULL,
    descripcion      TEXT,
    version          INTEGER       NOT NULL DEFAULT 1,
    estado           VARCHAR(30),
    trigger_type     VARCHAR(30),
    cron_expression  VARCHAR(60),
    webhook_secret   VARCHAR(255),
    adjacency_matrix TEXT,
    created_at       TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS nodes (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(150)  NOT NULL,
    type          VARCHAR(50)   NOT NULL,
    positionx     INTEGER       NOT NULL DEFAULT 0,
    positiony     INTEGER       NOT NULL DEFAULT 0,
    description   VARCHAR(2000),
    enabled       BOOLEAN       NOT NULL DEFAULT TRUE,
    timeout       INTEGER       NOT NULL DEFAULT 0,
    max_retries   INTEGER       NOT NULL DEFAULT 0,
    retry_delay   INTEGER       NOT NULL DEFAULT 0,
    workflow_id   UUID          REFERENCES workflows(id) ON DELETE SET NULL,
    CONSTRAINT nodes_type_check CHECK (type IN (
        'AI_NODE',
        'HUMAN_IN_THE_LOOP_NODE',
        'TRIGGER_NODE',
        'TRANSFORMATION_NODE',
        'TOOL_NODE',
        'INTERNAL_TOOL_NODE',
        'CODE_NODE',
        'RAG_NODE',
        'DECISION_NODE',
        'PARALLEL_EXECUTION_NODE'
    ))
);

CREATE TABLE IF NOT EXISTS ai_nodes (
    node_id             UUID    PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    model_id            UUID    NOT NULL,
    prompt_template     TEXT    NOT NULL,
    temperature         INTEGER NOT NULL DEFAULT 70,
    top_p               INTEGER NOT NULL DEFAULT 100,
    max_tokens          INTEGER NOT NULL DEFAULT 1024,
    frequency_penalty   INTEGER NOT NULL DEFAULT 0,
    presence_penalty    INTEGER NOT NULL DEFAULT 0,
    output_schema       TEXT,
    force_structure     BOOLEAN NOT NULL DEFAULT FALSE,
    use_tools           BOOLEAN NOT NULL DEFAULT FALSE,
    use_memory          BOOLEAN NOT NULL DEFAULT FALSE,
    output_key          VARCHAR(200)
);

CREATE TABLE IF NOT EXISTS trigger_nodes (
    node_id      UUID        PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    trigger_type VARCHAR(50),
    config       TEXT
);

CREATE TABLE IF NOT EXISTS code_nodes (
    node_id  UUID        PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    language VARCHAR(50) NOT NULL,
    content  TEXT        NOT NULL
);

CREATE TABLE IF NOT EXISTS tool_nodes (
    node_id              UUID PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    server_ids           TEXT,
    tool_names_by_server TEXT,
    model                VARCHAR(255),
    instructions         TEXT,
    output_key           VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS internal_tool_nodes (
    node_id        UUID         PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    application    VARCHAR(64)  NOT NULL,
    tool_name      VARCHAR(255) NOT NULL,
    input_mapping  TEXT,
    output_mapping TEXT,
    output_key     VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS transformation_nodes (
    node_id             UUID          PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    transformation_type VARCHAR(50),
    expression          VARCHAR(2000),
    input_schema        TEXT,
    output_schema       TEXT
);

CREATE TABLE IF NOT EXISTS human_in_the_loop_nodes (
    node_id          UUID          PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    user_prompt      TEXT          NOT NULL,
    answer_type      VARCHAR(50)   NOT NULL,
    answer_options   TEXT,
    timeout_sec      FLOAT         NOT NULL DEFAULT 300,
    timeout_action   VARCHAR(100)  NOT NULL,
    default_answer   TEXT,
    assigned_role    VARCHAR(100),
    assigned_user_id UUID,
    save_response    BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS rag_nodes (
    node_id              UUID         PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    top_k                INTEGER      NOT NULL DEFAULT 5,
    similarity_treshold  INTEGER      NOT NULL DEFAULT 80,
    reranker             VARCHAR(100),
    chunk_overlap        INTEGER      NOT NULL DEFAULT 0,
    scope_permissions    TEXT
);

CREATE TABLE IF NOT EXISTS decision_nodes (
    node_id    UUID          PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    expression VARCHAR(2000) NOT NULL,
    mode       VARCHAR(100)  NOT NULL
);

CREATE TABLE IF NOT EXISTS parallel_execution_nodes (
    node_id          UUID PRIMARY KEY REFERENCES nodes(id) ON DELETE CASCADE,
    execution_nodes  TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_nodes_workflow_id ON nodes (workflow_id);
