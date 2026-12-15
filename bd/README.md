# Database (`bd/`)

Versioned PostgreSQL 17 SQL migrations for **DH Extras**.

## Conventions
- **Engine:** PostgreSQL 17 (shared VPS instance in production; local `postgres:17` container on `127.0.0.1:5433` via `deploy/deploy-dev/compose.yml`).
- **Naming:** 100% English snake_case for tables, columns, indexes, constraints, and functions.
- **Blue/Green Compatibility:** Every migration must remain backward-compatible with the previous application version during rolling blue/green deployments (nullable or defaulted new columns, two-step renames/drops, `CREATE INDEX CONCURRENTLY` for large existing tables).
- **Execution:** Applied in lexical order by `backend/src/shared/infrastructure/db/migrate.ts` (tracked in `schema_migrations`).

## Migrations
- `001_initial_schema.sql`: `users` (`full_name`, `username`, `password_hash`, `role`, `is_active`), `refresh_tokens` (SHA-256 hashed rotating tokens with family revocation), `work_entries` (`UNIQUE (user_id, entry_type, work_date)`, `is_valid_lot_array` constraint enforcing `^[A-Z](0[1-9]|[1-9][0-9])$` without duplicates).
