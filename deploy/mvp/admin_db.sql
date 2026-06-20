-- Schema: admin_db  (admin-service)
-- \c admin_db

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS users (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)  NOT NULL UNIQUE,
    display_name    VARCHAR(120)  NOT NULL,
    status          VARCHAR(30)   NOT NULL,
    created_by      UUID,
    updated_by      UUID,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now(),
    archived_at     TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roles (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(80)   NOT NULL UNIQUE,
    name            VARCHAR(120)  NOT NULL,
    description     TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS authorities (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(120)  NOT NULL UNIQUE,
    name            VARCHAR(120)  NOT NULL,
    description     TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS departments (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(80)   NOT NULL UNIQUE,
    name            VARCHAR(120)  NOT NULL,
    description     TEXT,
    created_at      TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id         UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         UUID          NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_by     UUID,
    assigned_at     TIMESTAMP     NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT uk_user_roles_user_id UNIQUE (user_id)
);

CREATE TABLE IF NOT EXISTS user_authorities (
    user_id         UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    authority_id    UUID          NOT NULL REFERENCES authorities(id) ON DELETE CASCADE,
    assigned_by     UUID,
    assigned_at     TIMESTAMP     NOT NULL DEFAULT now(),
    expires_at      TIMESTAMP,
    PRIMARY KEY (user_id, authority_id)
);

CREATE TABLE IF NOT EXISTS user_departments (
    user_id         UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    department_id   UUID          NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    assigned_by     UUID,
    assigned_at     TIMESTAMP     NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, department_id),
    CONSTRAINT uk_user_departments_user_id UNIQUE (user_id)
);

CREATE INDEX IF NOT EXISTS idx_users_status                   ON users (status);
CREATE INDEX IF NOT EXISTS idx_user_roles_role_id             ON user_roles (role_id);
CREATE INDEX IF NOT EXISTS idx_user_authorities_authority_id  ON user_authorities (authority_id);
CREATE INDEX IF NOT EXISTS idx_user_departments_department_id ON user_departments (department_id);

INSERT INTO roles (code, name, description) VALUES
    ('ROLE_USER',  'User',          'Can access the workflow creation and execution view'),
    ('ROLE_IT',    'IT',            'Can access support and workflow schema views'),
    ('ROLE_ADMIN', 'Administrator', 'Can access administration, logs and monitoring views')
ON CONFLICT (code) DO NOTHING;

INSERT INTO authorities (code, name, description) VALUES
    ('workflow:create',        'Create workflow',         'Allows creating workflows'),
    ('workflow:read',          'Read workflow',           'Allows viewing workflows'),
    ('workflow:update',        'Update workflow',         'Allows editing workflows'),
    ('workflow:execute',       'Execute workflow',        'Allows running workflows'),
    ('workflow:schema:read',   'Read workflow schema',    'Allows viewing workflow schema definitions'),
    ('workflow:schema:create', 'Create workflow schema',  'Allows creating workflow schemas'),
    ('workflow:schema:update', 'Update workflow schema',  'Allows editing workflow schemas'),
    ('support:read',           'Read support context',    'Allows viewing support information'),
    ('support:assist',         'Assist users',            'Allows supporting end users'),
    ('users:read',             'Read users',              'Allows listing and viewing users'),
    ('users:create',           'Create users',            'Allows creating users'),
    ('users:update',           'Update users',            'Allows updating users'),
    ('users:disable',          'Disable users',           'Allows disabling users'),
    ('logs:read',              'Read logs',               'Allows viewing audit and platform logs'),
    ('monitoring:read',        'Read monitoring',         'Allows viewing monitoring and health information')
ON CONFLICT (code) DO NOTHING;

INSERT INTO departments (code, name, description) VALUES
    ('DERECHO',     'Derecho',     'Legal department'),
    ('CONTADURIA',  'Contaduria',  'Accounting department'),
    ('OPERACIONES', 'Operaciones', 'Operations department')
ON CONFLICT (code) DO NOTHING;
