# MVP deployment — SQL scripts

Una sola instancia de PostgreSQL compartida por todos los servicios (refleja la
lista de bases de datos productiva).

## Mapa de bases de datos

| Database              | Servicio dueño              | Schema                  |
|-----------------------|-----------------------------|-------------------------|
| `admin_db`            | admin-service               | `admin_db.sql`          |
| `audit_db`            | audit-service               | `audit_db.sql` (placeholder) |
| `auth_db`             | auth-service                | `auth_db.sql`           |
| `authorization_db`    | authorization-service       | `authorization_db.sql` (placeholder) |
| `execution_db`        | execution-service           | `execution_db.sql`      |
| `mcp_registry_db`     | mcp-registry-service        | `mcp_registry_db.sql`   |
| `tool_execution_db`   | tools-execution-service     | `tool_execution_db.sql` (placeholder) |
| `vault_db`            | vault-service               | `vault_db.sql`          |
| `workflow_db`         | workflow-service            | `workflow_db.sql`       |

`rag-service` corre en su propia instancia de Postgres con `pgvector` —
ver `rag_db.sql.standalone`.

## Orden de aplicación

```bash
psql -U postgres -f 00-create-databases.sql

psql -U postgres -d admin_db          -f admin_db.sql
psql -U postgres -d audit_db          -f audit_db.sql
psql -U postgres -d auth_db           -f auth_db.sql
psql -U postgres -d authorization_db  -f authorization_db.sql
psql -U postgres -d execution_db      -f execution_db.sql
psql -U postgres -d mcp_registry_db   -f mcp_registry_db.sql
psql -U postgres -d tool_execution_db -f tool_execution_db.sql
psql -U postgres -d vault_db          -f vault_db.sql
psql -U postgres -d workflow_db       -f workflow_db.sql

# Instancia separada (pgvector):
psql -U postgres -h rag-postgres -d rag_db -f rag_db.sql.standalone
```

## Notas

- `audit_db`, `authorization_db` y `tool_execution_db` son placeholders: sus
  servicios actuales no exponen entidades JPA pero las DBs existen en
  producción para uso futuro.
- `execution_db` en docker-compose usa H2 in-memory; en MVP el servicio se
  configura contra Postgres usando estas tablas.
- `rag_db.sql.standalone` requiere la extensión `pgvector` (dim por defecto = 1024).
