import { readdir, readFile } from "node:fs/promises";
import path from "node:path";
import { StdoutLogger, type Logger } from "../logger";
import { LazyPgDatabase, type Database } from "./pool";

const MIGRATION_LOCK_KEY = 84729103;

export async function runMigrations(
  db: Database,
  migrationsDir: string,
  logger: Logger = new StdoutLogger("INFO"),
): Promise<string[]> {
  const entries = await readdir(migrationsDir);
  const sqlFiles = entries.filter((name) => name.endsWith(".sql")).sort();

  const appliedNow: string[] = [];

  await db.withTransaction(async (tx) => {
    await tx.query("SELECT pg_advisory_xact_lock($1)", [MIGRATION_LOCK_KEY]);
    await tx.query(`
      CREATE TABLE IF NOT EXISTS schema_migrations (
        version TEXT PRIMARY KEY,
        applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
      );
    `);

    const existing = await tx.query<{ version: string }>(
      "SELECT version FROM schema_migrations",
    );
    const appliedSet = new Set(existing.rows.map((r) => r.version));

    for (const fileName of sqlFiles) {
      if (appliedSet.has(fileName)) continue;
      const fullPath = path.join(migrationsDir, fileName);
      const sql = await readFile(fullPath, "utf8");
      await tx.query(sql);
      await tx.query("INSERT INTO schema_migrations (version) VALUES ($1)", [fileName]);
      appliedNow.push(fileName);
      logger.info("migration_applied", { version: fileName });
    }
  });

  if (appliedNow.length === 0) {
    logger.info("migrations_up_to_date");
  }
  return appliedNow;
}

export function resolveDefaultMigrationsDir(): string {
  const envDir = process.env.MIGRATIONS_DIR?.trim();
  if (envDir) return path.resolve(envDir);
  // Works both in repo layout (backend/src/shared/infrastructure/db -> bd/migrations)
  // and inside Docker container (/app/migrations).
  return path.resolve(import.meta.dir, "../../../../../bd/migrations");
}

if (import.meta.main) {
  const logger = new StdoutLogger("INFO");
  const databaseUrl = process.env.DATABASE_URL?.trim() || null;
  if (!databaseUrl) {
    logger.error("migration_missing_database_url");
    process.exit(1);
  }
  const db = new LazyPgDatabase(databaseUrl, 2, logger);
  try {
    const dir = resolveDefaultMigrationsDir();
    const applied = await runMigrations(db, dir, logger);
    logger.info("migration_completed", { appliedCount: applied.length });
  } catch (error) {
    logger.error("migration_failed", { error });
    process.exitCode = 1;
  } finally {
    await db.close();
  }
}
