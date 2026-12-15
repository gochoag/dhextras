import path from "node:path";
import type { AppConfig } from "../../../src/shared/config";
import type { Clock, YearMonth } from "../../../src/shared/domain/clock";
import { runMigrations } from "../../../src/shared/infrastructure/db/migrate";
import { LazyPgDatabase, type Database } from "../../../src/shared/infrastructure/db/pool";
import { createApp, type AppInstance } from "../../../src/shared/infrastructure/http/app";
import { SilentLogger } from "../../../src/shared/infrastructure/logger";

export const TEST_JWT_SECRET = "test-suite-jwt-secret-key-minimum-32-characters-long";

export class FakeClock implements Clock {
  private currentDate: Date;
  private readonly formatter: Intl.DateTimeFormat;

  constructor(initialIsoDateTime = "2026-12-15T18:30:00-05:00", timeZone = "America/Guayaquil") {
    this.currentDate = new Date(initialIsoDateTime);
    this.formatter = new Intl.DateTimeFormat("en-CA", {
      timeZone,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    });
  }

  setIso(isoDateTime: string): void {
    this.currentDate = new Date(isoDateTime);
  }

  advanceSeconds(seconds: number): void {
    this.currentDate = new Date(this.currentDate.getTime() + seconds * 1000);
  }

  now(): Date {
    return new Date(this.currentDate.getTime());
  }

  todayIso(): string {
    const parts = this.formatter.formatToParts(this.currentDate);
    const y = parts.find((p) => p.type === "year")?.value ?? "1970";
    const m = parts.find((p) => p.type === "month")?.value ?? "01";
    const d = parts.find((p) => p.type === "day")?.value ?? "01";
    return `${y}-${m}-${d}`;
  }

  currentYearMonth(): YearMonth {
    const [y, m] = this.todayIso().split("-").map(Number);
    return { year: y!, month: m! };
  }
}

export function getTestDatabaseUrl(): string {
  return (
    process.env.TEST_DATABASE_URL?.trim() ||
    process.env.DATABASE_URL?.trim() ||
    "postgresql://dhextras_dev:dhextras_dev_password@127.0.0.1:5434/dhextras_dev"
  );
}

export function getMigrationsDir(): string {
  return path.resolve(import.meta.dir, "../../../../bd/migrations");
}

export async function createTestDb(): Promise<Database> {
  const db = new LazyPgDatabase(getTestDatabaseUrl(), 4, new SilentLogger());
  await runMigrations(db, getMigrationsDir(), new SilentLogger());
  return db;
}

export async function resetDatabase(db: Database): Promise<void> {
  await db.query("TRUNCATE TABLE work_entries, refresh_tokens, users RESTART IDENTITY CASCADE");
}

export function buildTestConfig(overrides: Partial<AppConfig> = {}): AppConfig {
  return {
    port: 8000,
    databaseUrl: getTestDatabaseUrl(),
    jwtSecret: TEST_JWT_SECRET,
    appTimezone: "America/Guayaquil",
    pgPoolMax: 4,
    accessTokenTtlSeconds: 900,
    refreshTokenTtlDays: 30,
    logLevel: "ERROR",
    trustProxy: true,
    maxBodyBytes: 32768,
    ...overrides,
  };
}

export function createTestApp(db: Database, clock: Clock, configOverrides: Partial<AppConfig> = {}): AppInstance {
  return createApp(buildTestConfig(configOverrides), {
    db,
    clock,
    logger: new SilentLogger(),
  });
}

export function makeJsonRequest(
  pathWithQuery: string,
  options: {
    method?: string;
    body?: unknown;
    token?: string;
    headers?: Record<string, string>;
  } = {},
): Request {
  const headers: Record<string, string> = {
    ...(options.headers ?? {}),
  };
  if (options.token) {
    headers.Authorization = `Bearer ${options.token}`;
  }
  let body: string | undefined;
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(options.body);
  }
  return new Request(`http://127.0.0.1:8000${pathWithQuery}`, {
    method: options.method ?? "GET",
    headers,
    body,
  });
}
