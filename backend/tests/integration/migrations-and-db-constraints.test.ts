import { afterAll, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { runMigrations } from "../../src/shared/infrastructure/db/migrate";
import type { Database } from "../../src/shared/infrastructure/db/pool";
import { SilentLogger } from "../../src/shared/infrastructure/logger";
import { createTestDb, getMigrationsDir, resetDatabase } from "./helpers/test-harness";

async function expectPgError(
  promise: Promise<unknown>,
  expectedCode: string,
  expectedConstraint?: string,
): Promise<void> {
  try {
    await promise;
  } catch (err) {
    const pgErr = err as { code?: string; constraint?: string };
    expect(pgErr.code).toBe(expectedCode);
    if (expectedConstraint) {
      expect(pgErr.constraint).toBe(expectedConstraint);
    }
    return;
  }
  throw new Error(`Expected PostgreSQL error ${expectedCode}${expectedConstraint ? ` (${expectedConstraint})` : ""}`);
}

describe("PostgreSQL 17 migrations and database-level constraints", () => {
  let db: Database;
  const validHash = "$argon2id$v=19$m=19456,t=2,p=1$abcdefghijklmnop$1234567890abcdef";

  beforeAll(async () => {
    db = await createTestDb();
  });

  beforeEach(async () => {
    await resetDatabase(db);
  });

  afterAll(async () => {
    await db.close();
  });

  test("runMigrations is idempotent on an already migrated database", async () => {
    const appliedAgain = await runMigrations(db, getMigrationsDir(), new SilentLogger());
    expect(appliedAgain).toEqual([]);

    const rows = await db.query<{ version: string }>("SELECT version FROM schema_migrations");
    expect(rows.rows.map((r) => r.version)).toContain("001_initial_schema.sql");
  });

  test("users table enforces exact check and unique constraints at DB level", async () => {
    await expectPgError(
      db.query(
        "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, $4)",
        ["Carlos Mendoza", "CarlosM", validHash, "worker"],
      ),
      "23514",
      "users_username_check",
    );

    await expectPgError(
      db.query(
        "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, $4)",
        ["Carlos Mendoza", "carlos.m", validHash, "manager"],
      ),
      "23514",
      "users_role_check",
    );

    await expectPgError(
      db.query(
        "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, $4)",
        ["Al", "carlos.m", validHash, "worker"],
      ),
      "23514",
      "users_full_name_check",
    );

    await expectPgError(
      db.query(
        "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, $4)",
        ["Carlos Mendoza", "carlos.m", "short-hash", "worker"],
      ),
      "23514",
      "users_password_hash_check",
    );
  });

  test("work_entries enforces is_valid_lot_array (including 30/31 boundary and NULLs), entry_type, and unique constraint", async () => {
    const userRes = await db.query<{ id: string }>(
      "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, 'worker') RETURNING id",
      ["Carlos Mendoza", "carlos.m", validHash],
    );
    const userId = userRes.rows[0]!.id;

    // Invalid lot arrays rejected by work_entries_lots_check (23514)
    const thirtyOneLots = Array.from({ length: 31 }, (_, i) => `A${String(i + 1).padStart(2, "0")}`);
    for (const badLots of [
      ["A00"],
      ["Ñ01"],
      ["A10", "A10"],
      [],
      ["a10"],
      ["A1"],
      thirtyOneLots,
    ]) {
      await expectPgError(
        db.query(
          "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'hours', '2026-12-15', $2::text[])",
          [userId, badLots],
        ),
        "23514",
        "work_entries_lots_check",
      );
    }

    // ARRAY[NULL] rejected by work_entries_lots_check (23514)
    await expectPgError(
      db.query(
        "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'hours', '2026-12-15', ARRAY[NULL]::text[])",
        [userId],
      ),
      "23514",
      "work_entries_lots_check",
    );

    // Invalid entry_type rejected by work_entries_entry_type_check (23514)
    await expectPgError(
      db.query(
        "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'overtime', '2026-12-15', ARRAY['A10'])",
        [userId],
      ),
      "23514",
      "work_entries_entry_type_check",
    );

    // Exactly 30 unique lots accepted
    const thirtyLots = Array.from({ length: 30 }, (_, i) => `A${String(i + 1).padStart(2, "0")}`);
    await db.query(
      "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'hours', '2026-12-15', $2::text[])",
      [userId, thirtyLots],
    );
    await db.query(
      "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'days', '2026-12-15', ARRAY['C02'])",
      [userId],
    );

    // Duplicate (user_id, entry_type, work_date) rejected with 23505 uq_work_entries_user_type_date
    await expectPgError(
      db.query(
        "INSERT INTO work_entries (user_id, entry_type, work_date, lots) VALUES ($1, 'hours', '2026-12-15', ARRAY['D04'])",
        [userId],
      ),
      "23505",
      "uq_work_entries_user_type_date",
    );
  });

  test("refresh_tokens constraints and ON DELETE CASCADE cleanup work cleanly", async () => {
    const userRes = await db.query<{ id: string }>(
      "INSERT INTO users (full_name, username, password_hash, role) VALUES ($1, $2, $3, 'worker') RETURNING id",
      ["Rosa Paredes", "rosa.p", validHash],
    );
    const userId = userRes.rows[0]!.id;
    const family = crypto.randomUUID();

    await expectPgError(
      db.query(
        `INSERT INTO refresh_tokens (user_id, token_hash, token_family, expires_at)
         VALUES ($1, 'not-a-sha256', $2, NOW() + INTERVAL '30 days')`,
        [userId, family],
      ),
      "23514",
      "refresh_tokens_token_hash_check",
    );

    await expectPgError(
      db.query(
        `INSERT INTO refresh_tokens (user_id, token_hash, token_family, created_at, expires_at)
         VALUES ($1, $2, $3, '2026-12-15T12:00:00Z', '2026-12-15T11:59:00Z')`,
        [userId, "a".repeat(64), family],
      ),
      "23514",
      "refresh_tokens_check",
    );

    // Valid token + work_entry cascade on user delete
    await db.query(
      `INSERT INTO refresh_tokens (user_id, token_hash, token_family, created_at, expires_at)
       VALUES ($1, $2, $3, '2024-05-01T12:00:00Z', '2024-05-31T12:00:00Z')`,
      [userId, "b".repeat(64), family],
    );
    await db.query(
      `INSERT INTO work_entries (user_id, entry_type, work_date, lots)
       VALUES ($1, 'hours', '2026-12-10', ARRAY['B04'])`,
      [userId],
    );

    await db.query("DELETE FROM users WHERE id = $1", [userId]);
    const remainingTokens = await db.query<{ c: string }>("SELECT COUNT(*)::text AS c FROM refresh_tokens");
    const remainingEntries = await db.query<{ c: string }>("SELECT COUNT(*)::text AS c FROM work_entries");
    expect(Number(remainingTokens.rows[0]!.c)).toBe(0);
    expect(Number(remainingEntries.rows[0]!.c)).toBe(0);
  });
});
