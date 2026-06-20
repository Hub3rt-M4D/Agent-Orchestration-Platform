# Kubernetes deployment — SQL scripts

Una instancia de PostgreSQL por servicio (un StatefulSet por microservicio que
persiste datos). Cada script se ejecuta dentro del pod de Postgres
correspondiente contra la DB creada vía `POSTGRES_DB` al arranque del
contenedor. No incluyen `CREATE DATABASE`: el operador/StatefulSet provisiona
la DB y monta el schema en `/docker-entrypoint-initdb.d/`.

## Mapeo servicio → schema

| Service                 | POSTGRES_DB         | Schema                          |
|-------------------------|---------------------|---------------------------------|
| admin-service           | `admin_db`          | `admin-service.sql`             |
| audit-service           | `audit_db`          | `audit-service.sql` (placeholder) |
| auth-service            | `auth_db`           | `auth-service.sql`              |
| authorization-service   | `authorization_db`  | `authorization-service.sql` (placeholder) |
| execution-service       | `execution_db`      | `execution-service.sql`         |
| mcp-registry-service    | `mcp_registry_db`   | `mcp-registry-service.sql`      |
| tools-execution-service | `tool_execution_db` | `tools-execution-service.sql` (placeholder) |
| vault-service           | `vault_db`          | `vault-service.sql`             |
| workflow-service        | `workflow_db`       | `workflow-service.sql`          |
| rag-service             | `rag_db`            | `rag-service.sql` (pgvector)    |

## Mount via ConfigMap (ejemplo)

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: auth-db-init
data:
  init.sql: |
    # contenido de auth-service.sql
---
# StatefulSet de Postgres del auth-service
volumeMounts:
  - name: init
    mountPath: /docker-entrypoint-initdb.d
volumes:
  - name: init
    configMap:
      name: auth-db-init
env:
  - name: POSTGRES_DB
    value: auth_db
```

## Notas

- `audit-service`, `authorization-service` y `tools-execution-service` no
  exponen entidades JPA en la rama actual. Sus schemas son placeholders
  porque las DBs existen en la lista productiva.
- `rag-service` requiere imagen con `pgvector` (e.g. `pgvector/pgvector:pg16`)
  y la dimensión está fija en 1024 (default de `EMBEDDING_DIMENSIONS`).
- Para migraciones evolutivas en RAG el equipo usa Alembic
  (`rag-service/migrations`); estos archivos son el estado consolidado al
  día de la migración 0004.
