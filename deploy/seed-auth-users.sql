-- ─────────────────────────────────────────────────────────────────────────────
-- Seed de usuarios de auth-service (auth_db).
-- Extraído de AuthUserSeeder.java (que se removió del código). Inyección directa.
-- Idempotente: ON CONFLICT (email) DO NOTHING; las authorities solo se insertan
-- cuando el usuario es nuevo.
-- ─────────────────────────────────────────────────────────────────────────────

-- admin@correo.com — ROLE_ADMIN / OPERACIONES
WITH new_user AS (
    INSERT INTO auth_users (id, email, display_name, password_hash, role_code, department_code, active)
    VALUES (gen_random_uuid(), 'admin@correo.com', 'Administrador',
            '$2a$10$PPSBqSehAfONhztV./inV.wsg9iAJ/h2Oo9OgfFpF76pAgVuvG6sq',
            'ROLE_ADMIN', 'OPERACIONES', true)
    ON CONFLICT (email) DO NOTHING
    RETURNING id
)
INSERT INTO auth_user_authorities (user_id, authority_code)
SELECT id, code FROM new_user, unnest(ARRAY[
    'workflow:create','workflow:read','workflow:update','workflow:execute',
    'workflow:schema:read','workflow:schema:create','workflow:schema:update',
    'support:read','support:assist','users:read','users:create','users:update',
    'users:disable','logs:read','monitoring:read']) AS code;

-- ti@correo.com — ROLE_IT / OPERACIONES
WITH new_user AS (
    INSERT INTO auth_users (id, email, display_name, password_hash, role_code, department_code, active)
    VALUES (gen_random_uuid(), 'ti@correo.com', 'Usuario TI',
            '$2a$10$IPPONWAl1tVnJY1VxlDPEOQ344HTacN55vOlUNblpVCq5ylSrItJG',
            'ROLE_IT', 'OPERACIONES', true)
    ON CONFLICT (email) DO NOTHING
    RETURNING id
)
INSERT INTO auth_user_authorities (user_id, authority_code)
SELECT id, code FROM new_user, unnest(ARRAY[
    'workflow:create','workflow:read','workflow:update','workflow:execute',
    'workflow:schema:read','workflow:schema:create','workflow:schema:update',
    'support:read']) AS code;

-- user@correo.com — ROLE_USER / DERECHO
WITH new_user AS (
    INSERT INTO auth_users (id, email, display_name, password_hash, role_code, department_code, active)
    VALUES (gen_random_uuid(), 'user@correo.com', 'Usuario Final',
            '$2a$10$50BNLNAsIJXrpDkhEYMoZOzuliaU2Mbh8jJ8.1ywnCVRjF9FM3Q1G',
            'ROLE_USER', 'DERECHO', true)
    ON CONFLICT (email) DO NOTHING
    RETURNING id
)
INSERT INTO auth_user_authorities (user_id, authority_code)
SELECT id, code FROM new_user, unnest(ARRAY[
    'workflow:create','workflow:read','workflow:execute']) AS code;
