-- 001_initial_schema.sql
-- Initial PostgreSQL 17 schema for DH Extras API.
-- Backward-compatible, idempotent DDL for blue/green VPS deployments.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Pure immutable validator enforcing lot rules at the database boundary:
-- 1 to 30 unique codes matching [A-Z][01-99] (ASCII A-Z excludes N-tilde, 00 invalid).
CREATE OR REPLACE FUNCTION is_valid_lot_array(codes TEXT[])
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
  SELECT
    codes IS NOT NULL
    AND cardinality(codes) BETWEEN 1 AND 30
    AND NOT EXISTS (
      SELECT 1
      FROM unnest(codes) AS lot_code
      WHERE lot_code IS NULL OR lot_code !~ '^[A-Z](0[1-9]|[1-9][0-9])$'
    )
    AND (SELECT count(DISTINCT lot_code) FROM unnest(codes) AS lot_code) = cardinality(codes);
$$;

CREATE TABLE IF NOT EXISTS users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  full_name TEXT NOT NULL CHECK (char_length(btrim(full_name)) BETWEEN 3 AND 120),
  username TEXT NOT NULL UNIQUE CHECK (
    username = lower(username)
    AND username ~ '^[a-z0-9._-]{3,40}$'
  ),
  password_hash TEXT NOT NULL CHECK (char_length(password_hash) >= 20),
  role TEXT NOT NULL CHECK (role IN ('worker', 'superadmin')),
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_users_role_active
  ON users (role, is_active);

CREATE TABLE IF NOT EXISTS refresh_tokens (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
  token_hash TEXT NOT NULL UNIQUE CHECK (token_hash ~ '^[a-f0-9]{64}$'),
  token_family UUID NOT NULL,
  device_label TEXT CHECK (device_label IS NULL OR char_length(device_label) <= 100),
  expires_at TIMESTAMPTZ NOT NULL,
  revoked_at TIMESTAMPTZ,
  replaced_by_id UUID REFERENCES refresh_tokens (id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_active
  ON refresh_tokens (user_id)
  WHERE revoked_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_family
  ON refresh_tokens (token_family);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at
  ON refresh_tokens (expires_at);

CREATE TABLE IF NOT EXISTS work_entries (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
  entry_type TEXT NOT NULL CHECK (entry_type IN ('hours', 'days')),
  work_date DATE NOT NULL,
  lots TEXT[] NOT NULL CHECK (is_valid_lot_array(lots)),
  created_by UUID REFERENCES users (id) ON DELETE SET NULL,
  updated_by UUID REFERENCES users (id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT uq_work_entries_user_type_date UNIQUE (user_id, entry_type, work_date)
);

CREATE INDEX IF NOT EXISTS idx_work_entries_user_type_date_desc
  ON work_entries (user_id, entry_type, work_date DESC);

CREATE INDEX IF NOT EXISTS idx_work_entries_date_type
  ON work_entries (work_date DESC, entry_type);

CREATE INDEX IF NOT EXISTS idx_work_entries_lots_gin
  ON work_entries USING GIN (lots);
