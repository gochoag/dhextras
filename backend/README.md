# Backend API (`backend/`)

Bun + TypeScript REST API for **DH Extras**, structured with Hexagonal / Clean Architecture by module.

## Module Structure
- `src/shared/`: configuration, typed domain errors, timezone clock port, structured stdout logger, bounded in-memory rate limiter, PostgreSQL pool & migration runner, HTTP router/middleware.
- `src/modules/auth/`: Argon2id password verification, HS256 short-lived JWT access tokens, rotating SHA-256 refresh tokens with family reuse revocation, login/refresh/logout/me endpoints.
- `src/modules/users/`: Superadmin-only worker provisioning (`fullName`, `username`, `password`), paginated directory with search and record counts, password reset with full session revocation.
- `src/modules/work-entries/`: strict `LotCode` (`[A-Z][01-99]` without `Ñ`, deduplicated) and `WorkDate` policies (worker current-month up to today; superadmin past + current month up to today), strict `user_id` isolation, idempotent upsert by `(user_id, entry_type, work_date)`, and paginated multi-filter queries.
- `src/cli/bootstrap-superadmin.ts`: CLI command executed inside the VPS container to create or rotate the initial superadmin account without exposing any public signup endpoint.

## Commands
- `bun install`
- `bun run migrate`
- `bun run bootstrap-superadmin -- --full-name "Admin" --username "admin" --password "..."`
- `bun run start`
- `bun run typecheck`
- `bun test`
