import { describe, expect, test } from "bun:test";
import { loadConfig } from "../../src/shared/config";

const VALID_SECRET = "unit-test-secret-key-at-least-32-characters-long";

describe("loadConfig", () => {
  test("loads safe defaults when only JWT_SECRET is provided", () => {
    const cfg = loadConfig({ JWT_SECRET: VALID_SECRET });
    expect(cfg).toEqual({
      port: 8000,
      databaseUrl: null,
      jwtSecret: VALID_SECRET,
      appTimezone: "America/Guayaquil",
      pgPoolMax: 8,
      accessTokenTtlSeconds: 900,
      refreshTokenTtlDays: 30,
      logLevel: "INFO",
      trustProxy: true,
      maxBodyBytes: 32768,
    });
  });

  test("parses TRUST_PROXY=false and custom valid ranges", () => {
    const cfg = loadConfig({
      JWT_SECRET: VALID_SECRET,
      PORT: "8080",
      PG_POOL_MAX: "5",
      TRUST_PROXY: "false",
      LOG_LEVEL: "warn",
      APP_TIMEZONE: "UTC",
    });
    expect(cfg.port).toBe(8080);
    expect(cfg.pgPoolMax).toBe(5);
    expect(cfg.trustProxy).toBe(false);
    expect(cfg.logLevel).toBe("WARN");
    expect(cfg.appTimezone).toBe("UTC");
  });

  test("rejects short JWT_SECRET, invalid timezone, out-of-range PG_POOL_MAX, and trailing garbage ints", () => {
    expect(() => loadConfig({ JWT_SECRET: "too-short" })).toThrow("JWT_SECRET");
    expect(() =>
      loadConfig({ JWT_SECRET: VALID_SECRET, APP_TIMEZONE: "Mars/Olympus" }),
    ).toThrow("APP_TIMEZONE");
    expect(() => loadConfig({ JWT_SECRET: VALID_SECRET, PG_POOL_MAX: "0" })).toThrow("PG_POOL_MAX");
    expect(() => loadConfig({ JWT_SECRET: VALID_SECRET, PG_POOL_MAX: "10" })).toThrow("PG_POOL_MAX");
    expect(() => loadConfig({ JWT_SECRET: VALID_SECRET, PG_POOL_MAX: "8abc" })).toThrow("PG_POOL_MAX");
    expect(() => loadConfig({ JWT_SECRET: VALID_SECRET, PORT: "8000px" })).toThrow("PORT");
  });
});
