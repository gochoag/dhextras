import { afterAll, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { createSuperadmin } from "../../src/cli/create-superadmin";
import type { Database } from "../../src/shared/infrastructure/db/pool";
import type { AppInstance } from "../../src/shared/infrastructure/http/app";
import {
  FakeClock,
  createTestApp,
  createTestDb,
  makeJsonRequest,
  resetDatabase,
} from "./helpers/test-harness";

describe("Work Entries API integration (IDOR isolation, month locks, timezone rollover, upsert, delete, filters)", () => {
  let db: Database;
  let clock: FakeClock;
  let app: AppInstance;
  let adminId: string;
  let adminToken: string;
  let worker1: { id: string; token: string };
  let worker2: { id: string; token: string };

  async function login(username: string, password: string, ip: string): Promise<string> {
    const res = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": ip },
        body: { username, password },
      }),
    );
    expect(res.status).toBe(200);
    return ((await res.json()) as { accessToken: string }).accessToken;
  }

  beforeAll(async () => {
    db = await createTestDb();
  });

  beforeEach(async () => {
    await resetDatabase(db);
    clock = new FakeClock("2026-12-15T18:30:00-05:00");
    app = createTestApp(db, clock);

    const admin = await createSuperadmin(db, {
      fullName: "Alex Admin",
      username: "admin.field",
      password: "AdminPassword123!",
    });
    adminId = admin.id;
    adminToken = await login("admin.field", "AdminPassword123!", "198.51.100.1");

    const w1Res = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: { fullName: "Carlos Mendoza", username: "worker.field1", password: "WorkerPass1" },
      }),
    );
    expect(w1Res.status).toBe(201);
    const w1Id = ((await w1Res.json()) as { worker: { id: string } }).worker.id;
    worker1 = { id: w1Id, token: await login("worker.field1", "WorkerPass1", "198.51.100.2") };

    const w2Res = await app.fetch(
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: adminToken,
        body: { fullName: "Rosa Paredes", username: "worker.field2", password: "WorkerPass2" },
      }),
    );
    expect(w2Res.status).toBe(201);
    const w2Id = ((await w2Res.json()) as { worker: { id: string } }).worker.id;
    worker2 = { id: w2Id, token: await login("worker.field2", "WorkerPass2", "198.51.100.3") };
  });

  afterAll(async () => {
    await db.close();
  });

  test("worker creates separate hours/days entries, upserts idempotently, and deletes own current-month entry", async () => {
    const createHours = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker1.token,
        body: { entryType: "hours", workDate: "2026-12-14", lots: ["a10", "B20", "c2"] },
      }),
    );
    expect(createHours.status).toBe(201);
    const hJson = (await createHours.json()) as {
      created: boolean;
      entry: { id: string; lots: string[]; literalFormat: string; workerFullName: string };
    };
    expect(hJson.created).toBe(true);
    expect(hJson.entry.lots).toEqual(["A10", "B20", "C2"]);
    expect(hJson.entry.literalFormat).toBe("14/12/2026 LOTE A10 y B20 y C2");
    expect(hJson.entry.workerFullName).toBe("Carlos Mendoza");

    const createDays = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker1.token,
        body: { entryType: "days", workDate: "2026-12-14", lots: ["D12"] },
      }),
    );
    expect(createDays.status).toBe(201);

    const updateHours = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker1.token,
        body: { entryType: "hours", workDate: "2026-12-14", lots: ["A10", "F5"] },
      }),
    );
    expect(updateHours.status).toBe(200);
    const updatedJson = (await updateHours.json()) as { created: boolean; entry: { id: string; lots: string[] } };
    expect(updatedJson.created).toBe(false);
    expect(updatedJson.entry.id).toBe(hJson.entry.id);
    expect(updatedJson.entry.lots).toEqual(["A10", "F5"]);

    // Worker deletes their own current-month hours entry -> 204 and removed from PostgreSQL
    const selfDelete = await app.fetch(
      makeJsonRequest(`/api/v1/work-entries/${hJson.entry.id}`, {
        method: "DELETE",
        token: worker1.token,
      }),
    );
    expect(selfDelete.status).toBe(204);

    const remainingDb = await db.query<{ entry_type: string }>(
      "SELECT entry_type FROM work_entries WHERE user_id = $1",
      [worker1.id],
    );
    expect(remainingDb.rows.map((r) => r.entry_type)).toEqual(["days"]);
  });

  test("enforces strict user_id IDOR isolation on read, upsert, and delete", async () => {
    const w2Create = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker2.token,
        body: { entryType: "hours", workDate: "2026-12-14", lots: ["F18"] },
      }),
    );
    expect(w2Create.status).toBe(201);
    const w2EntryId = ((await w2Create.json()) as { entry: { id: string } }).entry.id;

    // Worker 1 tries ?userId=worker2 -> receives 0 items
    const sneakRead = await app.fetch(
      makeJsonRequest(`/api/v1/work-entries?userId=${worker2.id}`, { token: worker1.token }),
    );
    expect(sneakRead.status).toBe(200);
    expect(((await sneakRead.json()) as { total: number }).total).toBe(0);

    // Worker 1 tries targetUserId=worker2 -> writes strictly to worker1
    const sneakWrite = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker1.token,
        body: { targetUserId: worker2.id, entryType: "hours", workDate: "2026-12-14", lots: ["A1"] },
      }),
    );
    expect(sneakWrite.status).toBe(201);
    expect(((await sneakWrite.json()) as { entry: { userId: string } }).entry.userId).toBe(worker1.id);

    // Worker 1 tries to delete Worker 2's entry -> 404 NOT_FOUND and Worker 2 entry intact
    const sneakDelete = await app.fetch(
      makeJsonRequest(`/api/v1/work-entries/${w2EntryId}`, {
        method: "DELETE",
        token: worker1.token,
      }),
    );
    expect(sneakDelete.status).toBe(404);
    expect(((await sneakDelete.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");

    const w2Read = await app.fetch(makeJsonRequest("/api/v1/work-entries", { token: worker2.token }));
    const w2Json = (await w2Read.json()) as { items: Array<{ id: string; lots: string[] }> };
    expect(w2Json.items).toHaveLength(1);
    expect(w2Json.items[0]!.id).toBe(w2EntryId);
    expect(w2Json.items[0]!.lots).toEqual(["F18"]);
  });

  test("enforces month locks, superadmin past-month update audit trail, timezone rollover, and future-date rejection", async () => {
    // Superadmin creates a forgotten November entry for worker1
    const adminPastCreate = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: adminToken,
        body: { targetUserId: worker1.id, entryType: "hours", workDate: "2026-11-27", lots: ["B4", "D12"] },
      }),
    );
    expect(adminPastCreate.status).toBe(201);
    const pastEntryId = ((await adminPastCreate.json()) as { entry: { id: string } }).entry.id;

    // Superadmin updates that same November entry -> 200, created: false, audit columns intact
    const adminPastUpdate = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: adminToken,
        body: { targetUserId: worker1.id, entryType: "hours", workDate: "2026-11-27", lots: ["B4", "E5"] },
      }),
    );
    expect(adminPastUpdate.status).toBe(200);
    const pastUpdJson = (await adminPastUpdate.json()) as { created: boolean; entry: { id: string; lots: string[] } };
    expect(pastUpdJson.created).toBe(false);
    expect(pastUpdJson.entry.id).toBe(pastEntryId);
    expect(pastUpdJson.entry.lots).toEqual(["B4", "E5"]);

    const auditRow = await db.query<{ created_by: string; updated_by: string }>(
      "SELECT created_by, updated_by FROM work_entries WHERE id = $1",
      [pastEntryId],
    );
    expect(auditRow.rows[0]).toEqual({ created_by: adminId, updated_by: adminId });

    // Worker can READ November archive, CANNOT upsert or delete November entry
    const workerPastRead = await app.fetch(
      makeJsonRequest("/api/v1/work-entries?entryType=hours&year=2026&month=11", { token: worker1.token }),
    );
    expect(workerPastRead.status).toBe(200);
    expect(((await workerPastRead.json()) as { total: number }).total).toBe(1);

    const workerPastWrite = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: worker1.token,
        body: { entryType: "hours", workDate: "2026-11-27", lots: ["B4"] },
      }),
    );
    expect(workerPastWrite.status).toBe(403);
    expect(((await workerPastWrite.json()) as { error: { code: string } }).error.code).toBe("PAST_MONTH_LOCKED");

    const workerPastDelete = await app.fetch(
      makeJsonRequest(`/api/v1/work-entries/${pastEntryId}`, {
        method: "DELETE",
        token: worker1.token,
      }),
    );
    expect(workerPastDelete.status).toBe(403);
    expect(((await workerPastDelete.json()) as { error: { code: string } }).error.code).toBe("PAST_MONTH_LOCKED");

    // Neither worker nor superadmin can write future dates or query future months
    for (const [token, extra] of [
      [worker1.token, {}],
      [adminToken, { targetUserId: worker1.id }],
    ] as const) {
      const futureWrite = await app.fetch(
        makeJsonRequest("/api/v1/work-entries", {
          method: "PUT",
          token,
          body: { ...extra, entryType: "hours", workDate: "2026-12-16", lots: ["A1"] },
        }),
      );
      expect(futureWrite.status).toBe(422);
      expect(((await futureWrite.json()) as { error: { code: string } }).error.code).toBe(
        "FUTURE_DATE_NOT_ALLOWED",
      );

      const futureMonthRead = await app.fetch(
        makeJsonRequest("/api/v1/work-entries?year=2027&month=1", { token }),
      );
      expect(futureMonthRead.status).toBe(422);
      expect(((await futureMonthRead.json()) as { error: { code: string } }).error.code).toBe(
        "FUTURE_DATE_NOT_ALLOWED",
      );
    }

    // Superadmin deletes November entry -> 204 AND verified removed from PostgreSQL
    const adminPastDelete = await app.fetch(
      makeJsonRequest(`/api/v1/work-entries/${pastEntryId}`, {
        method: "DELETE",
        token: adminToken,
      }),
    );
    expect(adminPastDelete.status).toBe(204);
    const afterDelete = await db.query("SELECT id FROM work_entries WHERE id = $1", [pastEntryId]);
    expect(afterDelete.rows).toHaveLength(0);

    // Timezone month-rollover API test: 2026-12-01T02:00:00Z = 2026-11-30 21:00 America/Guayaquil
    clock.setIso("2026-12-01T02:00:00Z");
    const rolloverToken = await login("worker.field1", "WorkerPass1", "198.51.100.4");
    const nov30Allowed = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: rolloverToken,
        body: { entryType: "hours", workDate: "2026-11-30", lots: ["A1"] },
      }),
    );
    expect(nov30Allowed.status).toBe(201);

    const dec1TooEarly = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: rolloverToken,
        body: { entryType: "hours", workDate: "2026-12-01", lots: ["A1"] },
      }),
    );
    expect(dec1TooEarly.status).toBe(422);
    expect(((await dec1TooEarly.json()) as { error: { code: string } }).error.code).toBe(
      "FUTURE_DATE_NOT_ALLOWED",
    );
  });

  test("superadmin multi-filter ledger, real pagination, wildcard escaping, and boundary error handling", async () => {
    for (const payload of [
      { targetUserId: worker1.id, entryType: "hours", workDate: "2026-12-14", lots: ["A10", "B20"] },
      { targetUserId: worker1.id, entryType: "days", workDate: "2026-12-13", lots: ["C2"] },
      { targetUserId: worker2.id, entryType: "hours", workDate: "2026-12-14", lots: ["F18", "B20"] },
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

    // Real pagination across 3 rows (limit=2, offset=0 -> hasMore=true; offset=2 -> 1 row, hasMore=false)
    const p1 = await app.fetch(
      makeJsonRequest("/api/v1/work-entries?year=2026&month=12&limit=2&offset=0", { token: adminToken }),
    );
    expect(p1.status).toBe(200);
    const p1Json = (await p1.json()) as { items: unknown[]; total: number; limit: number; offset: number; hasMore: boolean };
    expect(p1Json.total).toBe(3);
    expect(p1Json.items).toHaveLength(2);
    expect(p1Json.hasMore).toBe(true);

    const p2 = await app.fetch(
      makeJsonRequest("/api/v1/work-entries?year=2026&month=12&limit=2&offset=2", { token: adminToken }),
    );
    expect(p2.status).toBe(200);
    const p2Json = (await p2.json()) as { items: Array<{ entryType: string }>; total: number; hasMore: boolean };
    expect(p2Json.total).toBe(3);
    expect(p2Json.items).toHaveLength(1);
    expect(p2Json.hasMore).toBe(false);
    expect(p2Json.items[0]!.entryType).toBe("days");

    // Lot filter "b20" -> 2 matches
    const byLot = await app.fetch(
      makeJsonRequest("/api/v1/work-entries?year=2026&month=12&lot=b20", { token: adminToken }),
    );
    expect(byLot.status).toBe(200);
    const byLotJson = (await byLot.json()) as { items: Array<{ workerFullName: string }>; total: number };
    expect(byLotJson.total).toBe(2);
    expect(byLotJson.items.map((i) => i.workerFullName)).toEqual(["Carlos Mendoza", "Rosa Paredes"]);

    // Escaped SQL wildcards (%, _, \) in lot search return 0
    for (const badPattern of ["%25", "A__", "%5C"]) {
      const r = await app.fetch(
        makeJsonRequest(`/api/v1/work-entries?lot=${badPattern}`, { token: adminToken }),
      );
      expect(r.status).toBe(200);
      expect(((await r.json()) as { total: number }).total).toBe(0);
    }

    // Superadmin missing targetUserId -> 400; invalid/superadmin targetUserId -> 404
    const missingTarget = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: adminToken,
        body: { entryType: "hours", workDate: "2026-12-15", lots: ["A1"] },
      }),
    );
    expect(missingTarget.status).toBe(400);
    expect(((await missingTarget.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");

    for (const invalidTarget of ["not-a-uuid", crypto.randomUUID(), adminId]) {
      const badTarget = await app.fetch(
        makeJsonRequest("/api/v1/work-entries", {
          method: "PUT",
          token: adminToken,
          body: { targetUserId: invalidTarget, entryType: "hours", workDate: "2026-12-15", lots: ["A1"] },
        }),
      );
      expect(badTarget.status).toBe(404);
      expect(((await badTarget.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");
    }

    // HTTP-level validation for invalid lots, invalid calendar date, partial month params, bad entryType, bad UUID/encoding
    for (const [badBody, expectedCode] of [
      [{ entryType: "hours", workDate: "2026-12-15", lots: ["A0"] }, "INVALID_LOT_CODE"],
      [{ entryType: "hours", workDate: "2026-12-15", lots: ["A05"] }, "INVALID_LOT_CODE"],
      [{ entryType: "hours", workDate: "2026-12-15", lots: ["\u00D15"] }, "INVALID_LOT_CODE"],
      [{ entryType: "hours", workDate: "2026-12-15", lots: ["A10", "a10"] }, "INVALID_LOT_CODE"],
      [{ entryType: "hours", workDate: "2026-12-15", lots: [] }, "VALIDATION_ERROR"],
      [{ entryType: "hours", workDate: "2026-02-29", lots: ["A1"] }, "INVALID_WORK_DATE"],
    ] as const) {
      const r = await app.fetch(
        makeJsonRequest("/api/v1/work-entries", {
          method: "PUT",
          token: worker1.token,
          body: badBody,
        }),
      );
      expect(r.status).toBe(400);
      expect(((await r.json()) as { error: { code: string } }).error.code).toBe(expectedCode);
    }

    for (const badQuery of [
      "/api/v1/work-entries?year=2026",
      "/api/v1/work-entries?month=12",
      "/api/v1/work-entries?entryType=other",
      "/api/v1/work-entries?limit=abc",
    ]) {
      const r = await app.fetch(makeJsonRequest(badQuery, { token: adminToken }));
      expect(r.status).toBe(400);
      expect(((await r.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");
    }

    // Non-UUID userId filter returns clean empty list (200), never 500
    const badUserFilter = await app.fetch(
      makeJsonRequest("/api/v1/work-entries?userId=not-a-uuid", { token: adminToken }),
    );
    expect(badUserFilter.status).toBe(200);
    expect(((await badUserFilter.json()) as { total: number }).total).toBe(0);

    // Non-UUID delete -> 404; malformed percent-encoded path -> 400 (never 500)
    const badDelUuid = await app.fetch(
      makeJsonRequest("/api/v1/work-entries/not-a-uuid", { method: "DELETE", token: adminToken }),
    );
    expect(badDelUuid.status).toBe(404);
    expect(((await badDelUuid.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");

    const badDelEncoding = await app.fetch(
      makeJsonRequest("/api/v1/work-entries/%ZZ", { method: "DELETE", token: adminToken }),
    );
    expect(badDelEncoding.status).toBe(400);
    expect(((await badDelEncoding.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");
  });
});
