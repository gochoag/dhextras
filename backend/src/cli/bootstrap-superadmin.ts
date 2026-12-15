import { Argon2PasswordHasher } from "../modules/auth/infrastructure/argon2-password-hasher";
import {
  normalizeFullName,
  normalizeUsername,
  validatePassword,
} from "../modules/users/domain/user";
import { PgUserRepository } from "../modules/users/infrastructure/pg-user-repository";
import { LazyPgDatabase, type Database } from "../shared/infrastructure/db/pool";
import { StdoutLogger, type Logger } from "../shared/infrastructure/logger";

export interface BootstrapSuperadminInput {
  readonly fullName: string;
  readonly username: string;
  readonly password: string;
}

export async function bootstrapSuperadmin(
  db: Database,
  input: BootstrapSuperadminInput,
): Promise<{ id: string; username: string; created: boolean }> {
  const fullName = normalizeFullName(input.fullName);
  const username = normalizeUsername(input.username);
  const password = validatePassword(input.password);

  const hasher = new Argon2PasswordHasher();
  const passwordHash = await hasher.hash(password);
  const repo = new PgUserRepository(db);
  return repo.upsertSuperadmin({ fullName, username, passwordHash });
}

function parseCliArgs(argv: readonly string[]): {
  fullName?: string;
  username?: string;
  password?: string;
} {
  const out: { fullName?: string; username?: string; password?: string } = {};
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    const next = argv[i + 1];
    if (arg === "--full-name" && next) {
      out.fullName = next;
      i += 1;
    } else if (arg === "--username" && next) {
      out.username = next;
      i += 1;
    } else if (arg === "--password" && next) {
      out.password = next;
      i += 1;
    }
  }
  return out;
}

if (import.meta.main) {
  const logger: Logger = new StdoutLogger("INFO");
  const databaseUrl = process.env.DATABASE_URL?.trim() || null;
  if (!databaseUrl) {
    logger.error("bootstrap_missing_database_url");
    process.exit(1);
  }

  const parsed = parseCliArgs(process.argv.slice(2));
  const fullName = parsed.fullName ?? process.env.SUPERADMIN_FULL_NAME ?? "";
  const username = parsed.username ?? process.env.SUPERADMIN_USERNAME ?? "";
  const password = parsed.password ?? process.env.SUPERADMIN_PASSWORD ?? "";

  if (!fullName || !username || !password) {
    process.stderr.write(
      "Usage: bun run bootstrap-superadmin -- --full-name \"Admin Name\" --username \"admin\" --password \"secret\"\n" +
        "Or set SUPERADMIN_FULL_NAME, SUPERADMIN_USERNAME, and SUPERADMIN_PASSWORD environment variables.\n",
    );
    process.exit(2);
  }

  const db = new LazyPgDatabase(databaseUrl, 2, logger);
  try {
    const result = await bootstrapSuperadmin(db, { fullName, username, password });
    logger.info("superadmin_bootstrapped", {
      userId: result.id,
      username: result.username,
      action: result.created ? "created" : "updated",
    });
  } catch (error) {
    logger.error("bootstrap_superadmin_failed", { error });
    process.exitCode = 1;
  } finally {
    await db.close();
  }
}
