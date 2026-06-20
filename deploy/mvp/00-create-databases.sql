-- MVP bootstrap: crea todas las bases de datos de los servicios en una sola
-- instancia de PostgreSQL compartida. Ejecuta este script como superusuario
-- antes de correr los scripts por base de datos.
--
-- Lista derivada de la instancia productiva (excluyendo la DB `postgres`
-- por defecto):
--   admin_db, audit_db, auth_db, authorization_db, execution_db,
--   mcp_registry_db, tool_execution_db, vault_db, workflow_db
--
-- Nota: rag-service corre en su propia instancia de PostgreSQL con pgvector
-- (no comparte la instancia MVP). Ver rag_db.sql.

CREATE DATABASE admin_db;
CREATE DATABASE audit_db;
CREATE DATABASE auth_db;
CREATE DATABASE authorization_db;
CREATE DATABASE execution_db;
CREATE DATABASE mcp_registry_db;
CREATE DATABASE tool_execution_db;
CREATE DATABASE vault_db;
CREATE DATABASE workflow_db;
