import { createInterface } from "node:readline/promises";
import type { Readable, Writable } from "node:stream";
import { Argon2PasswordHasher } from "../modules/auth/infrastructure/argon2-password-hasher";
import {
  normalizeFullName,
  normalizeUsername,
  validatePassword,
} from "../modules/users/domain/user";
import { PgUserRepository } from "../modules/users/infrastructure/pg-user-repository";
import { LazyPgDatabase, type Database } from "../shared/infrastructure/db/pool";
import { StdoutLogger, type Logger } from "../shared/infrastructure/logger";

export interface CreateSuperadminInput {
  readonly fullName: string;
  readonly username: string;
  readonly password: string;
}

export interface PromptIo {
  readonly input: Readable & { isTTY?: boolean; isRaw?: boolean; setRawMode?: (mode: boolean) => void };
  readonly output: Writable;
}

export async function createSuperadmin(
  db: Database,
  input: CreateSuperadminInput,
): Promise<{ id: string; username: string; created: boolean }> {
  const fullName = normalizeFullName(input.fullName);
  const username = normalizeUsername(input.username);
  const password = validatePassword(input.password);

  const hasher = new Argon2PasswordHasher();
  const passwordHash = await hasher.hash(password);
  const repo = new PgUserRepository(db);
  return repo.upsertSuperadmin({ fullName, username, passwordHash });
}

export async function promptHiddenPasswordTty(
  label: string,
  input: PromptIo["input"],
  output: Writable,
): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    output.write(label);

    const previousRawMode = Boolean(input.isRaw);
    input.setRawMode?.(true);
    input.resume();

    let value = "";
    let escState: "none" | "esc" | "csi" | "ss3" = "none";
    let settled = false;

    const cleanup = () => {
      input.off("data", onData);
      input.off("end", onEnd);
      input.setRawMode?.(previousRawMode);
      input.pause();
    };

    const finishResolve = (result: string) => {
      if (settled) return;
      settled = true;
      cleanup();
      resolve(result);
    };

    const finishReject = (err: Error) => {
      if (settled) return;
      settled = true;
      cleanup();
      reject(err);
    };

    const onEnd = () => {
      output.write("\n");
      finishReject(new Error("Operation cancelled by user"));
    };

    const onData = (chunk: Buffer | string) => {
      const text = typeof chunk === "string" ? chunk : chunk.toString("utf8");
      for (const ch of text) {
        if (escState === "esc") {
          if (ch === "[") {
            escState = "csi";
          } else if (ch === "O") {
            escState = "ss3";
          } else {
            escState = "none";
          }
          continue;
        }
        if (escState === "csi") {
          // CSI sequence terminates at final byte in 0x40..0x7E
          const code = ch.charCodeAt(0);
          if (code >= 0x40 && code <= 0x7e) {
            escState = "none";
          }
          continue;
        }
        if (escState === "ss3") {
          escState = "none";
          continue;
        }

        if (ch === "\u001b") {
          escState = "esc";
          continue;
        }
        if (ch === "\r" || ch === "\n") {
          output.write("\n");
          finishResolve(value);
          return;
        }
        if (ch === "\u0003" || ch === "\u0004") {
          output.write("\n");
          finishReject(new Error("Operation cancelled by user"));
          return;
        }
        if (ch === "\u007f" || ch === "\b") {
          if (value.length > 0) {
            value = value.slice(0, -1);
            output.write("\b \b");
          }
          continue;
        }
        if (ch >= " ") {
          value += ch;
          output.write("*");
        }
      }
    };

    input.on("data", onData);
    input.once("end", onEnd);
  });
}

async function askRequiredLine(
  rl: ReturnType<typeof createInterface>,
  label: string,
): Promise<string> {
  try {
    return await rl.question(label);
  } catch {
    throw new Error("Unexpected end of input");
  }
}

export async function promptInteractiveInput(
  io: PromptIo = { input: process.stdin, output: process.stdout },
): Promise<CreateSuperadminInput> {
  if (!io.input.isTTY) {
    // Buffer lines via readline's async iterator so piped multi-line input that closes
    // immediately never loses queued lines between prompts.
    const rl = createInterface({ input: io.input, crlfDelay: Infinity });
    const iter = rl[Symbol.asyncIterator]();
    const readPipedLine = async (label: string): Promise<string> => {
      io.output.write(label);
      const step = await iter.next();
      if (step.done) {
        throw new Error("Unexpected end of input");
      }
      return step.value;
    };
    try {
      const fullName = (await readPipedLine("Full name (e.g. Alex Owner): ")).trim();
      const username = (await readPipedLine("Username (e.g. admin): ")).trim();
      const password = await readPipedLine("Password (min 6 chars): ");
      const confirm = await readPipedLine("Confirm password: ");
      if (password !== confirm) {
        throw new Error("Passwords do not match");
      }
      return { fullName, username, password };
    } finally {
      rl.close();
    }
  }

  const rl = createInterface({ input: io.input, output: io.output });
  let fullName = "";
  let username = "";
  try {
    fullName = (await askRequiredLine(rl, "Full name (e.g. Alex Owner): ")).trim();
    username = (await askRequiredLine(rl, "Username (e.g. admin): ")).trim();
  } finally {
    rl.close();
  }

  const password = await promptHiddenPasswordTty("Password (min 6 chars): ", io.input, io.output);
  const confirm = await promptHiddenPasswordTty("Confirm password: ", io.input, io.output);
  if (password !== confirm) {
    throw new Error("Passwords do not match");
  }

  return { fullName, username, password };
}

if (import.meta.main) {
  const logger: Logger = new StdoutLogger("INFO");
  const databaseUrl = process.env.DATABASE_URL?.trim() || null;
  if (!databaseUrl) {
    logger.error("create_superadmin_missing_database_url");
    process.stderr.write("DATABASE_URL is not set. Configure backend/.env before running this command.\n");
    process.exit(1);
  }

  const db = new LazyPgDatabase(databaseUrl, 2, logger);
  try {
    const input = await promptInteractiveInput();
    const result = await createSuperadmin(db, input);
    logger.info("superadmin_saved", {
      userId: result.id,
      username: result.username,
      action: result.created ? "created" : "updated",
    });
  } catch (error) {
    const message = error instanceof Error ? error.message : String(error);
    process.stderr.write(`Error: ${message}\n`);
    process.exitCode = 1;
  } finally {
    await db.close();
  }
}
