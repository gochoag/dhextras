import { afterAll, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { bootstrapSuperadmin } from "../../src/cli/bootstrap-superadmin";
import type { Database } from "../../src/shared/infrastructure/db/pool";
import type { AppInstance } from "../../src/shared/infrastructure/http/app";
import {
  FakeClock,
  createTestApp,
  createTestDb,
  makeJsonRequest,
  resetDatabase,
} from "./helpers/test-harness";

describe("Admin Users API integration (worker provisioning, pagination, wildcard escaping, password reset)", () => {
  let db: Database;
  let clock: FakeClock;
  let app: AppInstance;
  let adminToken: string;
  let adminRefreshToken: string;
  let adminId: string;

  beforeAll(async () => {
    db = await createTestDb();
  });

  beforeEach(async () => {
    await resetDatabase(db);
    clock = new FakeClock("2026-12-15T18:30:00-05:00");
    app = createTestApp(db, clock);

    const admin = await bootstrapSuperadmin(db, {
      fullName: "Alex Admin",
      username: "admin.field",
      password: "AdminPassword123!",
    });
    adminId = admin.id;

    const loginRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.1" },
        body: { username: "admin.field", password: "AdminPassword123!" },
      }),
    );
    expect(loginRes.status).toBe(200);
    const adminSession = (await loginRes.json()) as { accessToken: string; refreshToken: string };
    adminToken = adminSession.accessToken;
    adminRefreshToken = adminSession.refreshToken;
  });

  afterAll(async () => {
    await db.close();
  });

  test("superadmin creates worker with fullName + username + password, rejects invalid inputs and duplicates, and blocks workers with 403", async () => {
    const createRes = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: {
          fullName: "  Carlos   Mendoza  ",
          username: "Worker.Field1",
          password: "WorkerPass123",
        },
      }),
    );
    expect(createRes.status).toBe(201);
    const created = (await createRes.json()) as {
      worker: {
        id: string;
        fullName: string;
        username: string;
        role: string;
        hoursEntryCount: number;
        daysEntryCount: number;
      };
    };
    expect(created.worker.fullName).toBe("Carlos Mendoza");
    expect(created.worker.username).toBe("worker.field1");
    expect(created.worker.role).toBe("worker");
    expect(created.worker.hoursEntryCount).toBe(0);
    expect(created.worker.daysEntryCount).toBe(0);

    // Invalid inputs -> 400 VALIDATION_ERROR
    for (const badBody of [
      { fullName: "   ", username: "valid.user", password: "WorkerPass123" },
      { fullName: "Valid Name", username: "bad@email", password: "WorkerPass123" },
      { fullName: "Valid Name", username: "valid.user", password: "123" },
    ]) {
      const badRes = await app.fetch(
        makeJsonRequest("/api/v1/admin/workers", {
          method: "POST",
          token: adminToken,
          body: badBody,
        }),
      );
      expect(badRes.status).toBe(400);
      expect(((await badRes.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");
    }

    // Duplicate username returns 409 DUPLICATE_USERNAME
    const dupRes = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: {
          fullName: "Another Carlos",
          username: "worker.field1",
          password: "WorkerPass123",
        },
      }),
    );
    expect(dupRes.status).toBe(409);
    expect(((await dupRes.json()) as { error: { code: string } }).error.code).toBe("DUPLICATE_USERNAME");

    // Newly created worker can authenticate, but gets 403 FORBIDDEN on all admin routes
    const workerLogin = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.2" },
        body: { username: "worker.field1", password: "WorkerPass123" },
      }),
    );
    expect(workerLogin.status).toBe(200);
    const workerToken = ((await workerLogin.json()) as { accessToken: string }).accessToken;

    for (const req of [
      makeJsonRequest("/api/v1/admin/workers", { token: workerToken }),
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: workerToken,
        body: { fullName: "Hack User", username: "hack.user", password: "WorkerPass123" },
      }),
      makeJsonRequest(`/api/v1/admin/workers/${created.worker.id}/reset-password`, {
        method: "POST",
        token: workerToken,
        body: { newPassword: "NewPassword123" },
      }),
    ]) {
      const attempt = await app.fetch(req);
      expect(attempt.status).toBe(403);
      expect(((await attempt.json()) as { error: { code: string } }).error.code).toBe("FORBIDDEN");
    }
  });

  test("lists workers paginated across pages with clamping, search, wildcard escaping (%, _, \\), and accurate entry counts", async () => {
    const c1 = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: { fullName: "Carlos Mendoza", username: "worker.field1", password: "WorkerPass1" },
      }),
    );
    expect(c1.status).toBe(201);
    const worker1Id = ((await c1.json()) as { worker: { id: string } }).worker.id;

    const c2 = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: { fullName: "Rosa Paredes", username: "worker.field2", password: "WorkerPass2" },
      }),
    );
    expect(c2.status).toBe(201);

    // Log 2 hours dates and 1 days date for worker1
    for (const payload of [
      { targetUserId: worker1Id, entryType: "hours", workDate: "2026-12-14", lots: ["A10", "B20"] },
      { targetUserId: worker1Id, entryType: "hours", workDate: "2026-11-20", lots: ["C02"] },
      { targetUserId: worker1Id, entryType: "days", workDate: "2026-12-13", lots: ["D12"] },
    ]) {
      const r = await app.fetch(
        makeJsonRequest("/api/v1/work-entries", {
          method: "PUT",
          token: adminToken,
          body: payload,
        }),
      );
      expect(r.status).toBe(201);
    }

    // Page 1 and Page 2 pagination
    const page1 = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?limit=1&offset=0", { token: adminToken }),
    );
    expect(page1.status).toBe(200);
    const page1Json = (await page1.json()) as {
      items: Array<{ fullName: string; hoursEntryCount: number; daysEntryCount: number }>;
      total: number;
      hasMore: boolean;
    };
    expect(page1Json.total).toBe(2);
    expect(page1Json.hasMore).toBe(true);
    expect(page1Json.items[0]).toMatchObject({
      fullName: "Carlos Mendoza",
      hoursEntryCount: 2,
      daysEntryCount: 1,
    });

    const page2 = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?limit=1&offset=1", { token: adminToken }),
    );
    expect(page2.status).toBe(200);
    const page2Json = (await page2.json()) as {
      items: Array<{ fullName: string; username: string }>;
      total: number;
      hasMore: boolean;
    };
    expect(page2Json.total).toBe(2);
    expect(page2Json.hasMore).toBe(false);
    expect(page2Json.items[0]!.username).toBe("worker.field2");

    // Limit clamping (0 -> 1, 500 -> 100) and invalid query int -> 400
    const clampedHigh = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?limit=500", { token: adminToken }),
    );
    expect(clampedHigh.status).toBe(200);
    expect(((await clampedHigh.json()) as { limit: number }).limit).toBe(100);

    const clampedLow = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?limit=0", { token: adminToken }),
    );
    expect(clampedLow.status).toBe(200);
    expect(((await clampedLow.json()) as { limit: number }).limit).toBe(1);

    const badOffset = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?offset=-1", { token: adminToken }),
    );
    expect(badOffset.status).toBe(400);
    expect(((await badOffset.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");

    // Search by surname and by username
    const byName = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers?search=paredes", { token: adminToken }),
    );
    const byNameJson = (await byName.json()) as { items: Array<{ username: string }>; total: number };
    expect(byNameJson.total).toBe(1);
    expect(byNameJson.items[0]!.username).toBe("worker.field2");

    // SQL LIKE wildcards (%, _, \) must be treated literally and match 0 rows
    for (const encoded of ["%25", "_", "%5C"]) {
      const wildcardRes = await app.fetch(
        makeJsonRequest(`/api/v1/admin/workers?search=${encoded}`, { token: adminToken }),
      );
      expect(wildcardRes.status).toBe(200);
      expect(((await wildcardRes.json()) as { total: number }).total).toBe(0);
    }
  });

  test("resetting worker password revokes sessions, rejects bad UUID / malformed encoding / superadmin target cleanly", async () => {
    const createRes = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: { fullName: "Luis Herrera", username: "luis.h", password: "OldPassword1" },
      }),
    );
    expect(createRes.status).toBe(201);
    const workerId = ((await createRes.json()) as { worker: { id: string } }).worker.id;

    // Worker signs in on two phones
    const login1 = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.10" },
        body: { username: "luis.h", password: "OldPassword1" },
      }),
    );
    expect(login1.status).toBe(200);
    const s1 = (await login1.json()) as { refreshToken: string };

    const login2 = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.11" },
        body: { username: "luis.h", password: "OldPassword1" },
      }),
    );
    expect(login2.status).toBe(200);

    const resetRes = await app.fetch(
      makeJsonRequest(`/api/v1/admin/workers/${workerId}/reset-password`, {
        method: "POST",
        token: adminToken,
        body: { newPassword: "NewPassword99" },
      }),
    );
    expect(resetRes.status).toBe(200);
    expect(((await resetRes.json()) as { revokedSessions: number }).revokedSessions).toBe(2);

    // Old refresh token rejected with 401 INVALID_REFRESH_TOKEN
    const oldRefresh = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.10" },
        body: { refreshToken: s1.refreshToken },
      }),
    );
    expect(oldRefresh.status).toBe(401);
    expect(((await oldRefresh.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    // Old password rejected (401 INVALID_CREDENTIALS); new password works (200)
    const oldLogin = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.12" },
        body: { username: "luis.h", password: "OldPassword1" },
      }),
    );
    expect(oldLogin.status).toBe(401);
    expect(((await oldLogin.json()) as { error: { code: string } }).error.code).toBe("INVALID_CREDENTIALS");

    const newLogin = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.12" },
        body: { username: "luis.h", password: "NewPassword99" },
      }),
    );
    expect(newLogin.status).toBe(200);

    // Malformed percent encoding -> 400 VALIDATION_ERROR (never 500)
    const badEncoding = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers/%ZZ/reset-password", {
        method: "POST",
        token: adminToken,
        body: { newPassword: "NewPassword99" },
      }),
    );
    expect(badEncoding.status).toBe(400);
    expect(((await badEncoding.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");

    // Non-UUID / nonexistent ID -> 404 NOT_FOUND
    const badUuid = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers/not-a-uuid/reset-password", {
        method: "POST",
        token: adminToken,
        body: { newPassword: "NewPassword99" },
      }),
    );
    expect(badUuid.status).toBe(404);
    expect(((await badUuid.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");

    // Cannot reset superadmin via worker reset endpoint, and admin's session & password stay intact
    const adminReset = await app.fetch(
      makeJsonRequest(`/api/v1/admin/workers/${adminId}/reset-password`, {
        method: "POST",
        token: adminToken,
        body: { newPassword: "AnotherPassword1" },
      }),
    );
    expect(adminReset.status).toBe(404);
    expect(((await adminReset.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");

    const adminRefreshStillValid = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "192.0.2.1" },
        body: { refreshToken: adminRefreshToken },
      }),
    );
    expect(adminRefreshStillValid.status).toBe(200);
  });
});
