-- Schema: execution_db  (execution-service)
-- \c execution_db
--
-- Schema derivado de las entidades JPA: WorkflowExecutionEntity y HumanTaskEntity.
-- En docker-compose execution-service usa H2 in-memory; en MVP/k8 se persiste en Postgres.

CREATE TABLE IF NOT EXISTS workflow_executions (
    id                     UUID         PRIMARY KEY,
    workflow_id            UUID,
    workflow_name          VARCHAR(255),
    workflow_version       INTEGER,
    compiled_workflow_id   UUID,
    source_hash            VARCHAR(255),
    user_id                VARCHAR(255),
    session_id             VARCHAR(255),
    status                 VARCHAR(40)  NOT NULL,
    started_at             TIMESTAMP    NOT NULL,
    ended_at               TIMESTAMP,
    duration_ms            BIGINT,
    final_output           TEXT,
    error_message          TEXT,
    request_json           TEXT,
    result_json            TEXT,
    compiled_workflow_json TEXT
);

CREATE INDEX IF NOT EXISTS idx_workflow_executions_workflow_id ON workflow_executions (workflow_id);
CREATE INDEX IF NOT EXISTS idx_workflow_executions_user_id     ON workflow_executions (user_id);
CREATE INDEX IF NOT EXISTS idx_workflow_executions_status      ON workflow_executions (status);
CREATE INDEX IF NOT EXISTS idx_workflow_executions_started_at  ON workflow_executions (started_at DESC);

CREATE TABLE IF NOT EXISTS human_tasks (
    id                  UUID         PRIMARY KEY,
    workflow_id         UUID,
    node_id             UUID,
    user_id             VARCHAR(255),
    session_id          VARCHAR(255),
    output_key          VARCHAR(255),
    prompt              TEXT,
    answer_type         VARCHAR(50),
    answer_options_json TEXT,
    default_answer_json TEXT,
    state_json          TEXT,
    response_json       TEXT,
    timeout_action      VARCHAR(100),
    status              VARCHAR(40)  NOT NULL,
    created_at          TIMESTAMP    NOT NULL,
    expires_at          TIMESTAMP,
    completed_at        TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_human_tasks_workflow_id ON human_tasks (workflow_id);
CREATE INDEX IF NOT EXISTS idx_human_tasks_user_id     ON human_tasks (user_id);
CREATE INDEX IF NOT EXISTS idx_human_tasks_status      ON human_tasks (status);
