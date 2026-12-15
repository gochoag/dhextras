import { afterAll, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { bootstrapSuperadmin } from "../../src/cli/bootstrap-superadmin";
import { AppError } from "../../src/shared/domain/errors";
import type { Database } from "../../src/shared/infrastructure/db/pool";
import { createApp } from "../../src/shared/infrastructure/http/app";
import { SilentLogger } from "../../src/shared/infrastructure/logger";
import {
  FakeClock,
  buildTestConfig,
  createTestApp,
  createTestDb,
  makeJsonRequest,
  resetDatabase,
} from "./helpers/test-harness";

describe("Health endpoint (no-DB CI mode) and Superadmin CLI provisioning", () => {
  let db: Database;

  beforeAll(async () => {
    db = await createTestDb();
  });

  beforeEach(async () => {
    await resetDatabase(db);
  });

  afterAll(async () => {
    await db.close();
  });

  test("GET /health responds 200 without authentication and without DATABASE_URL", async () => {
    const noDbApp = createApp(buildTestConfig({ databaseUrl: null }), {
      logger: new SilentLogger(),
    });
    try {
      // Warm once before timing to avoid cold-start CI jitter.
      const warmup = await noDbApp.fetch(new Request("http://127.0.0.1:8000/health"));
      expect(warmup.status).toBe(200);

      const start = performance.now();
      const res = await noDbApp.fetch(new Request("http://127.0.0.1:8000/health"));
      const elapsedMs = performance.now() - start;

      expect(res.status).toBe(200);
      expect(elapsedMs).toBeLessThan(100);
      expect(await res.json()).toEqual({ status: "ok" });

      // Calling a DB-backed route when DATABASE_URL is absent returns 503 SERVICE_UNAVAILABLE cleanly.
      const loginNoDb = await noDbApp.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          body: { username: "admin", password: "Password123!" },
        }),
      );
      expect(loginNoDb.status).toBe(503);
      expect(((await loginNoDb.json()) as { error: { code: string } }).error.code).toBe(
        "SERVICE_UNAVAILABLE",
      );
    } finally {
      await noDbApp.close();
    }
  });

  test("bootstrapSuperadmin creates account, rotates password & fullName idempotently, and refuses worker collision", async () => {
    const clock = new FakeClock("2026-12-15T18:30:00-05:00");
    const app = createTestApp(db, clock);

    const first = await bootstrapSuperadmin(db, {
      fullName: "Alex Owner",
      username: "Admin.VPS",
      password: "InitialSuperPassword1!",
    });
    expect(first.created).toBe(true);
    expect(first.username).toBe("admin.vps");

    const login1 = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.50" },
        body: { username: "admin.vps", password: "InitialSuperPassword1!" },
      }),
    );
    expect(login1.status).toBe(200);
    const session1 = (await login1.json()) as {
      accessToken: string;
      refreshToken: string;
      user: { role: string };
    };
    expect(session1.user.role).toBe("superadmin");

    // Re-running bootstrap rotates password, updates fullName, and revokes existing refresh tokens
    const second = await bootstrapSuperadmin(db, {
      fullName: "Alex Owner Updated",
      username: "admin.vps",
      password: "RotatedSuperPassword2!",
    });
    expect(second.created).toBe(false);
    expect(second.id).toBe(first.id);

    const oldRefresh = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.50" },
        body: { refreshToken: session1.refreshToken },
      }),
    );
    expect(oldRefresh.status).toBe(401);
    expect(((await oldRefresh.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    const oldPasswordLogin = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.50" },
        body: { username: "admin.vps", password: "InitialSuperPassword1!" },
      }),
    );
    expect(oldPasswordLogin.status).toBe(401);
    expect(((await oldPasswordLogin.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_CREDENTIALS",
    );

    const login2 = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.50" },
        body: { username: "admin.vps", password: "RotatedSuperPassword2!" },
      }),
    );
    expect(login2.status).toBe(200);
    const login2Body = (await login2.json()) as {
      accessToken: string;
      user: { fullName: string };
    };
    expect(login2Body.user.fullName).toBe("Alex Owner Updated");

    // Create a worker, then prove bootstrapSuperadmin refuses worker username collision with 409 DUPLICATE_USERNAME
    const workerCreate = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: login2Body.accessToken,
        body: { fullName: "Carlos Mendoza", username: "carlos.worker", password: "WorkerPass123" },
      }),
    );
    expect(workerCreate.status).toBe(201);

    try {
      await bootstrapSuperadmin(db, {
        fullName: "Hijack Attempt",
        username: "carlos.worker",
        password: "RotatedSuperPassword2!",
      });
      throw new Error("Expected DUPLICATE_USERNAME AppError");
    } catch (err) {
      expect(err).toBeInstanceOf(AppError);
      expect((err as AppError).code).toBe("DUPLICATE_USERNAME");
      expect((err as AppError).statusCode).toBe(409);
    }

    // Confirm worker row stayed role='worker' and original fullName untouched
    const workerRow = await db.query<{ role: string; full_name: string }>(
      "SELECT role, full_name FROM users WHERE username = 'carlos.worker'",
    );
    expect(workerRow.rows[0]).toEqual({ role: "worker", full_name: "Carlos Mendoza" });
  });
});
