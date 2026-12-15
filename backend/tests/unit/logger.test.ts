import { describe, expect, test } from "bun:test";
import { StdoutLogger, sanitizeLogFields } from "../../src/shared/infrastructure/logger";

describe("StdoutLogger and recursive secret redaction", () => {
  test("redacts sensitive keys at top level, inside nested objects, and inside arrays", () => {
    const sanitized = sanitizeLogFields({
      username: "worker.field1",
      password: "plain-password",
      nested: {
        accessToken: "jwt-value",
        headers: {
          Authorization: "Bearer super-secret-jwt",
          cookie: "sid=123",
          safeHeader: "ok",
        },
      },
      items: [
        { passwordHash: "$argon2id$secret", label: "visible" },
        { jwtSecret: "top-secret" },
      ],
      err: new Error("safe error message"),
    });

    expect(sanitized.username).toBe("worker.field1");
    expect(sanitized.password).toBe("[REDACTED]");
    expect((sanitized.nested as Record<string, unknown>).accessToken).toBe("[REDACTED]");
    const headers = (sanitized.nested as { headers: Record<string, unknown> }).headers;
    expect(headers.Authorization).toBe("[REDACTED]");
    expect(headers.cookie).toBe("[REDACTED]");
    expect(headers.safeHeader).toBe("ok");

    const items = sanitized.items as Array<Record<string, unknown>>;
    expect(items[0]!.passwordHash).toBe("[REDACTED]");
    expect(items[0]!.label).toBe("visible");
    expect(items[1]!.jwtSecret).toBe("[REDACTED]");
    expect(sanitized.err).toEqual({ name: "Error", message: "safe error message" });
  });

  test("handles circular references safely without throwing", () => {
    const cyclic: Record<string, unknown> = { ok: true };
    cyclic.self = cyclic;
    const result = sanitizeLogFields(cyclic);
    expect(result.ok).toBe(true);
    expect(result.self).toBe("[CIRCULAR]");
  });

  test("filters emitted lines according to LOG_LEVEL", () => {
    const lines: string[] = [];
    const logger = new StdoutLogger("WARN", (line) => lines.push(line));

    logger.info("ignored_info", { secret: "abc" });
    logger.warn("warn_event", { token: "raw-token", ok: 1 });
    logger.error("error_event", { body: { password: "raw-password" } });

    expect(lines).toHaveLength(2);
    const first = JSON.parse(lines[0]!) as Record<string, unknown>;
    const second = JSON.parse(lines[1]!) as { body: Record<string, unknown> };
    expect(first.level).toBe("WARN");
    expect(first.token).toBe("[REDACTED]");
    expect(second.body.password).toBe("[REDACTED]");
  });
});
