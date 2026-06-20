-- Seed de servidores MCP administrados.
-- Ejecutar contra mcp_registry_db, no contra workflow_db.
--
-- No registra tokens de usuario ni secretos de acceso. Los tokens personales
-- siguen viviendo en vault-service bajo las conexiones MCP por usuario.
--
-- IDs fijos consumidos por workflow-service.tool_nodes:
--   GitLab          ef5179a9-7e03-45ff-b8e0-302a2ef86165
--   Microsoft Graph 33e7bb46-7737-417a-b57b-c41a188b1f34

BEGIN;

CREATE TABLE IF NOT EXISTS public.mcp_servers (
    id uuid PRIMARY KEY,
    name varchar(120) NOT NULL UNIQUE,
    description varchar(500),
    transport_type varchar(20) NOT NULL,
    url varchar(500),
    command varchar(255),
    args text,
    auth_header_name varchar(120),
    auth_secret_key varchar(160),
    status varchar(10) NOT NULL,
    created_by uuid,
    created_at timestamp NOT NULL DEFAULT now(),
    updated_at timestamp NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF to_regclass('public.mcp_tool_policies') IS NOT NULL THEN
        DELETE FROM public.mcp_tool_policies
        WHERE server_id IN (
            SELECT id
            FROM public.mcp_servers
            WHERE lower(name) IN ('gitlab', 'microsoft graph')
              AND id NOT IN (
                  'ef5179a9-7e03-45ff-b8e0-302a2ef86165'::uuid,
                  '33e7bb46-7737-417a-b57b-c41a188b1f34'::uuid
              )
        );
    END IF;
END $$;

DELETE FROM public.mcp_servers
WHERE lower(name) = 'gitlab'
  AND id <> 'ef5179a9-7e03-45ff-b8e0-302a2ef86165'::uuid;

DELETE FROM public.mcp_servers
WHERE lower(name) = 'microsoft graph'
  AND id <> '33e7bb46-7737-417a-b57b-c41a188b1f34'::uuid;

INSERT INTO public.mcp_servers (
    id,
    name,
    description,
    transport_type,
    url,
    command,
    args,
    auth_header_name,
    auth_secret_key,
    status,
    created_by,
    created_at,
    updated_at
) VALUES
(
    'ef5179a9-7e03-45ff-b8e0-302a2ef86165'::uuid,
    'GitLab',
    'Servidor MCP interno para herramientas de GitLab.',
    'SSE',
    'http://gitlab-mcp:3001/sse',
    NULL,
    NULL,
    NULL,
    NULL,
    'ACTIVE',
    NULL,
    now(),
    now()
),
(
    '33e7bb46-7737-417a-b57b-c41a188b1f34'::uuid,
    'Microsoft Graph',
    'Servidor MCP para herramientas de Microsoft Graph usadas por agentes.',
    'STREAMABLE_HTTP',
    'https://mcp.svc.cloud.microsoft/enterprise',
    NULL,
    NULL,
    NULL,
    NULL,
    'ACTIVE',
    NULL,
    now(),
    now()
)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    transport_type = EXCLUDED.transport_type,
    url = EXCLUDED.url,
    command = EXCLUDED.command,
    args = EXCLUDED.args,
    auth_header_name = EXCLUDED.auth_header_name,
    auth_secret_key = EXCLUDED.auth_secret_key,
    status = EXCLUDED.status,
    updated_at = now();

COMMIT;
