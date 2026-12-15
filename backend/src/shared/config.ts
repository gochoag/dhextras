export type LogLevel = "INFO" | "WARN" | "ERROR";

export interface AppConfig {
  readonly port: number;
  readonly databaseUrl: string | null;
  readonly jwtSecret: string;
  readonly appTimezone: string;
  readonly pgPoolMax: number;
  readonly accessTokenTtlSeconds: number;
  readonly refreshTokenTtlDays: number;
  readonly logLevel: LogLevel;
  readonly trustProxy: boolean;
  readonly maxBodyBytes: number;
}

function parseIntInRange(raw: string | undefined, fallback: number, min: number, max: number, name: string): number {
  if (raw === undefined || raw.trim() === "") return fallback;
  const trimmed = raw.trim();
  if (!/^-?\d+$/.test(trimmed)) {
    throw new Error(`Invalid environment variable ${name}: expected integer between ${min} and ${max}`);
  }
  const parsed = Number.parseInt(trimmed, 10);
  if (!Number.isSafeInteger(parsed) || parsed < min || parsed > max) {
    throw new Error(`Invalid environment variable ${name}: expected integer between ${min} and ${max}`);
  }
  return parsed;
}

function parseLogLevel(raw: string | undefined): LogLevel {
  const normalized = (raw ?? "INFO").trim().toUpperCase();
  if (normalized === "INFO" || normalized === "WARN" || normalized === "ERROR") {
    return normalized;
  }
  return "INFO";
}

function validateTimezone(timeZone: string): string {
  try {
    new Intl.DateTimeFormat("en-CA", { timeZone }).format(new Date());
    return timeZone;
  } catch {
    throw new Error(`Invalid APP_TIMEZONE: ${timeZone}`);
  }
}

export function loadConfig(env: Record<string, string | undefined> = process.env): AppConfig {
  const databaseUrl = env.DATABASE_URL?.trim() || null;
  const jwtSecret = env.JWT_SECRET?.trim() || "";
  if (jwtSecret.length < 32) {
    throw new Error("JWT_SECRET must be set and at least 32 characters long");
  }

  return {
    port: parseIntInRange(env.PORT, 8000, 1, 65535, "PORT"),
    databaseUrl,
    jwtSecret,
    appTimezone: validateTimezone(env.APP_TIMEZONE?.trim() || "America/Guayaquil"),
    // Shared VPS Postgres role limit is 20 connections; blue/green runs 2 instances simultaneously.
    pgPoolMax: parseIntInRange(env.PG_POOL_MAX, 8, 1, 9, "PG_POOL_MAX"),
    accessTokenTtlSeconds: parseIntInRange(env.ACCESS_TOKEN_TTL_SECONDS, 900, 60, 86400, "ACCESS_TOKEN_TTL_SECONDS"),
    refreshTokenTtlDays: parseIntInRange(env.REFRESH_TOKEN_TTL_DAYS, 30, 1, 180, "REFRESH_TOKEN_TTL_DAYS"),
    logLevel: parseLogLevel(env.LOG_LEVEL),
    trustProxy: (env.TRUST_PROXY ?? "true").trim().toLowerCase() !== "false",
    maxBodyBytes: parseIntInRange(env.MAX_BODY_BYTES, 32768, 1024, 1048576, "MAX_BODY_BYTES"),
  };
}
