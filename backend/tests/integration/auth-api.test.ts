import { afterAll, beforeAll, beforeEach, describe, expect, test } from "bun:test";
import { Argon2PasswordHasher } from "../../src/modules/auth/infrastructure/argon2-password-hasher";
import type { Database } from "../../src/shared/infrastructure/db/pool";
import type { AppInstance } from "../../src/shared/infrastructure/http/app";
import {
  FakeClock,
  createTestApp,
  createTestDb,
  makeJsonRequest,
  resetDatabase,
} from "./helpers/test-harness";

describe("Auth API integration (Argon2id, JWT, refresh rotation, concurrency, rate limiting, disabled enforcement)", () => {
  let db: Database;
  let clock: FakeClock;
  let app: AppInstance;
  const hasher = new Argon2PasswordHasher();

  async function seedUser(params: {
    fullName: string;
    username: string;
    password: string;
    role: "worker" | "superadmin";
    isActive?: boolean;
  }): Promise<string> {
    const hash = await hasher.hash(params.password);
    const res = await db.query<{ id: string }>(
      `INSERT INTO users (full_name, username, password_hash, role, is_active)
       VALUES ($1, $2, $3, $4, $5)
       RETURNING id`,
      [params.fullName, params.username, hash, params.role, params.isActive ?? true],
    );
    return res.rows[0]!.id;
  }

  beforeAll(async () => {
    db = await createTestDb();
  });

  beforeEach(async () => {
    await resetDatabase(db);
    clock = new FakeClock("2026-12-15T18:30:00-05:00");
    app = createTestApp(db, clock);
  });

  afterAll(async () => {
    await db.close();
  });

  test("logs in with case-insensitive username, returns /me profile, and sets security headers", async () => {
    const userId = await seedUser({
      fullName: "Carlos Mendoza",
      username: "worker.field1",
      password: "Password123!",
      role: "worker",
    });

    const loginRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.10" },
        body: { username: "  WORKER.FIELD1 ", password: "Password123!", deviceLabel: "Android A14" },
      }),
    );

    expect(loginRes.status).toBe(200);
    expect(loginRes.headers.get("X-Content-Type-Options")).toBe("nosniff");
    expect(loginRes.headers.get("Cache-Control")).toBe("no-store");
    expect(loginRes.headers.get("Location")).toBeNull();

    const body = (await loginRes.json()) as {
      accessToken: string;
      refreshToken: string;
      expiresIn: number;
      user: { id: string; fullName: string; username: string; role: string };
    };
    expect(body.accessToken.split(".").length).toBe(3);
    expect(body.refreshToken.length).toBeGreaterThanOrEqual(32);
    expect(body.expiresIn).toBe(900);
    expect(body.user).toEqual({
      id: userId,
      fullName: "Carlos Mendoza",
      username: "worker.field1",
      role: "worker",
    });

    const stored = await db.query<{ token_hash: string }>(
      "SELECT token_hash FROM refresh_tokens WHERE user_id = $1",
      [userId],
    );
    expect(stored.rows.length).toBe(1);
    expect(stored.rows[0]!.token_hash).not.toBe(body.refreshToken);
    expect(stored.rows[0]!.token_hash).toMatch(/^[a-f0-9]{64}$/);

    const meRes = await app.fetch(makeJsonRequest("/api/v1/auth/me", { token: body.accessToken }));
    expect(meRes.status).toBe(200);
    const meJson = (await meRes.json()) as {
      user: { id: string; fullName: string; username: string; role: string };
    };
    expect(meJson.user).toEqual({
      id: userId,
      fullName: "Carlos Mendoza",
      username: "worker.field1",
      role: "worker",
    });
  });

  test("works deterministically with historical FakeClock dates and expires refresh tokens after TTL", async () => {
    const historicalClock = new FakeClock("2024-05-01T12:00:00-05:00");
    const historicalApp = createTestApp(db, historicalClock);

    const userId = await seedUser({
      fullName: "Carlos Mendoza",
      username: "worker.history",
      password: "Password123!",
      role: "worker",
    });

    const loginRes = await historicalApp.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.15" },
        body: { username: "worker.history", password: "Password123!" },
      }),
    );
    expect(loginRes.status).toBe(200);
    const { refreshToken: token1 } = (await loginRes.json()) as { refreshToken: string };

    // Rotate 10 days later (still within 30-day TTL on 2024 timeline)
    historicalClock.advanceSeconds(10 * 24 * 60 * 60);
    const refreshOk = await historicalApp.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.15" },
        body: { refreshToken: token1 },
      }),
    );
    expect(refreshOk.status).toBe(200);
    const { refreshToken: token2 } = (await refreshOk.json()) as { refreshToken: string };

    // Advance past 30-day TTL -> refresh must fail with 401 INVALID_REFRESH_TOKEN and mark revoked_at in DB
    historicalClock.advanceSeconds(30 * 24 * 60 * 60);
    const refreshExpired = await historicalApp.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.15" },
        body: { refreshToken: token2 },
      }),
    );
    expect(refreshExpired.status).toBe(401);
    expect(((await refreshExpired.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    const activeRows = await db.query<{ c: string }>(
      "SELECT COUNT(*)::text AS c FROM refresh_tokens WHERE user_id = $1 AND revoked_at IS NULL",
      [userId],
    );
    expect(Number(activeRows.rows[0]!.c)).toBe(0);
  });

  test("rejects wrong password, unknown user, disabled-user oracle check, bad Authorization headers, and null JWT header without 500", async () => {
    await seedUser({
      fullName: "Carlos Mendoza",
      username: "carlos.m",
      password: "CorrectPassword1",
      role: "worker",
    });
    await seedUser({
      fullName: "Disabled Worker",
      username: "disabled.user",
      password: "CorrectPassword1",
      role: "worker",
      isActive: false,
    });

    const badPass = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.11" },
        body: { username: "carlos.m", password: "WrongPassword9" },
      }),
    );
    expect(badPass.status).toBe(401);
    expect(((await badPass.json()) as { error: { code: string } }).error.code).toBe("INVALID_CREDENTIALS");

    const unknownUser = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.11" },
        body: { username: "nobody.here", password: "WrongPassword9" },
      }),
    );
    expect(unknownUser.status).toBe(401);
    expect(((await unknownUser.json()) as { error: { code: string } }).error.code).toBe("INVALID_CREDENTIALS");

    // Disabled user with WRONG password must return 401 INVALID_CREDENTIALS (no account-status oracle)
    const disabledWrongPass = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.11" },
        body: { username: "disabled.user", password: "WrongPassword9" },
      }),
    );
    expect(disabledWrongPass.status).toBe(401);
    expect(((await disabledWrongPass.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_CREDENTIALS",
    );

    // Disabled user with CORRECT password returns 403 ACCOUNT_DISABLED
    const disabledRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.11" },
        body: { username: "disabled.user", password: "CorrectPassword1" },
      }),
    );
    expect(disabledRes.status).toBe(403);
    expect(((await disabledRes.json()) as { error: { code: string } }).error.code).toBe("ACCOUNT_DISABLED");

    // Missing / malformed Authorization headers and null-header JWT must return 401 UNAUTHORIZED (never 500)
    const missingAuth = await app.fetch(makeJsonRequest("/api/v1/work-entries"));
    expect(missingAuth.status).toBe(401);
    expect(((await missingAuth.json()) as { error: { code: string } }).error.code).toBe("UNAUTHORIZED");

    const nullHeaderJwt = await app.fetch(
      makeJsonRequest("/api/v1/auth/me", { token: "bnVsbA.e30.sig" }),
    );
    expect(nullHeaderJwt.status).toBe(401);
    expect(((await nullHeaderJwt.json()) as { error: { code: string } }).error.code).toBe("UNAUTHORIZED");

    const okLogin = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.12" },
        body: { username: "carlos.m", password: "CorrectPassword1" },
      }),
    );
    expect(okLogin.status).toBe(200);
    const { accessToken } = (await okLogin.json()) as { accessToken: string };

    // Extra trailing segment in Authorization header rejected
    const extraSegment = await app.fetch(
      new Request("http://127.0.0.1:8000/api/v1/auth/me", {
        headers: { Authorization: `Bearer ${accessToken} extra` },
      }),
    );
    expect(extraSegment.status).toBe(401);
    expect(((await extraSegment.json()) as { error: { code: string } }).error.code).toBe("UNAUTHORIZED");

    // Tampered signature and expired token both return 401 UNAUTHORIZED
    const tampered = `${accessToken.slice(0, -4)}AAAA`;
    const tamperedRes = await app.fetch(makeJsonRequest("/api/v1/auth/me", { token: tampered }));
    expect(tamperedRes.status).toBe(401);
    expect(((await tamperedRes.json()) as { error: { code: string } }).error.code).toBe("UNAUTHORIZED");

    clock.advanceSeconds(901);
    const expiredRes = await app.fetch(makeJsonRequest("/api/v1/auth/me", { token: accessToken }));
    expect(expiredRes.status).toBe(401);
    expect(((await expiredRes.json()) as { error: { code: string } }).error.code).toBe("UNAUTHORIZED");
  });

  test("disabling a worker or superadmin mid-session immediately blocks all protected routes and revokes refresh family", async () => {
    const workerId = await seedUser({
      fullName: "Carlos Mendoza",
      username: "worker.mid",
      password: "Password123!",
      role: "worker",
    });
    const adminId = await seedUser({
      fullName: "Alex Admin",
      username: "admin.mid",
      password: "Password123!",
      role: "superadmin",
    });

    const wSession = (await (
      await app.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: { "X-Real-IP": "203.0.113.40" },
          body: { username: "worker.mid", password: "Password123!" },
        }),
      )
    ).json()) as { accessToken: string; refreshToken: string };

    const aSession = (await (
      await app.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: { "X-Real-IP": "203.0.113.41" },
          body: { username: "admin.mid", password: "Password123!" },
        }),
      )
    ).json()) as { accessToken: string; refreshToken: string };

    // Create one entry before disabling worker
    const entryCreate = await app.fetch(
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: wSession.accessToken,
        body: { entryType: "hours", workDate: "2026-12-15", lots: ["A10"] },
      }),
    );
    expect(entryCreate.status).toBe(201);
    const entryId = ((await entryCreate.json()) as { entry: { id: string } }).entry.id;

    // Disable both accounts directly in PostgreSQL mid-session
    await db.query("UPDATE users SET is_active = FALSE WHERE id IN ($1, $2)", [workerId, adminId]);

    // Worker's live access token is rejected with 403 ACCOUNT_DISABLED on every protected route
    for (const req of [
      makeJsonRequest("/api/v1/auth/me", { token: wSession.accessToken }),
      makeJsonRequest("/api/v1/work-entries", { token: wSession.accessToken }),
      makeJsonRequest("/api/v1/work-entries", {
        method: "PUT",
        token: wSession.accessToken,
        body: { entryType: "hours", workDate: "2026-12-15", lots: ["B20"] },
      }),
      makeJsonRequest(`/api/v1/work-entries/${entryId}`, {
        method: "DELETE",
        token: wSession.accessToken,
      }),
    ]) {
      const res = await app.fetch(req);
      expect(res.status).toBe(403);
      expect(((await res.json()) as { error: { code: string } }).error.code).toBe("ACCOUNT_DISABLED");
    }

    // Worker refresh fails with 403 ACCOUNT_DISABLED and revokes token family in DB
    const wRefresh = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.40" },
        body: { refreshToken: wSession.refreshToken },
      }),
    );
    expect(wRefresh.status).toBe(403);
    expect(((await wRefresh.json()) as { error: { code: string } }).error.code).toBe("ACCOUNT_DISABLED");
    const activeWorkerTokens = await db.query<{ c: string }>(
      "SELECT COUNT(*)::text AS c FROM refresh_tokens WHERE user_id = $1 AND revoked_at IS NULL",
      [workerId],
    );
    expect(Number(activeWorkerTokens.rows[0]!.c)).toBe(0);

    // Disabled superadmin is blocked on all admin endpoints with 403 ACCOUNT_DISABLED
    for (const req of [
      makeJsonRequest("/api/v1/admin/workers", { token: aSession.accessToken }),
      makeJsonRequest("/api/v1/admin/workers", {
        method: "POST",
        token: aSession.accessToken,
        body: { fullName: "New Person", username: "new.person", password: "Password123!" },
      }),
      makeJsonRequest(`/api/v1/admin/workers/${workerId}/reset-password`, {
        method: "POST",
        token: aSession.accessToken,
        body: { newPassword: "NewPassword123!" },
      }),
    ]) {
      const res = await app.fetch(req);
      expect(res.status).toBe(403);
      expect(((await res.json()) as { error: { code: string } }).error.code).toBe("ACCOUNT_DISABLED");
    }
  });

  test("rotates refresh tokens sequentially and serializes concurrent parallel refreshes safely", async () => {
    const userId = await seedUser({
      fullName: "Rosa Paredes",
      username: "rosa.p",
      password: "Password123!",
      role: "worker",
    });

    const loginRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.20" },
        body: { username: "rosa.p", password: "Password123!" },
      }),
    );
    expect(loginRes.status).toBe(200);
    const session1 = (await loginRes.json()) as { refreshToken: string };

    // Sequential rotation -> token #2
    const refresh1 = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.20" },
        body: { refreshToken: session1.refreshToken },
      }),
    );
    expect(refresh1.status).toBe(200);
    const session2 = (await refresh1.json()) as { refreshToken: string };
    expect(session2.refreshToken).not.toBe(session1.refreshToken);

    // Sequential replay of rotated token #1 revokes token #2 as well
    const replayRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.21" },
        body: { refreshToken: session1.refreshToken },
      }),
    );
    expect(replayRes.status).toBe(401);
    expect(((await replayRes.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    const afterReuse = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.20" },
        body: { refreshToken: session2.refreshToken },
      }),
    );
    expect(afterReuse.status).toBe(401);
    expect(((await afterReuse.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    // Parallel race condition test: fresh login + 4 simultaneous refreshes with the exact same token
    const login2 = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.22" },
        body: { username: "rosa.p", password: "Password123!" },
      }),
    );
    expect(login2.status).toBe(200);
    const { refreshToken: raceToken } = (await login2.json()) as { refreshToken: string };

    const raceResponses = await Promise.all(
      Array.from({ length: 4 }, (_, i) =>
        app.fetch(
          makeJsonRequest("/api/v1/auth/refresh", {
            method: "POST",
            headers: { "X-Real-IP": `203.0.113.${50 + i}` },
            body: { refreshToken: raceToken },
          }),
        ),
      ),
    );

    const statuses = raceResponses.map((r) => r.status).sort();
    // Exactly one wins the row lock (200); all 3 concurrent losers see revoked_at != null and return 401
    expect(statuses).toEqual([200, 401, 401, 401]);

    // Because concurrent reuse triggered family revocation, 0 active tokens remain in that compromised family
    const remainingActive = await db.query<{ c: string }>(
      "SELECT COUNT(*)::text AS c FROM refresh_tokens WHERE user_id = $1 AND revoked_at IS NULL",
      [userId],
    );
    expect(Number(remainingActive.rows[0]!.c)).toBe(0);
  });

  test("logout revokes single device, leaves other devices valid, prevents cross-user logout IDOR, and supports allDevices", async () => {
    await seedUser({
      fullName: "Carlos Mendoza",
      username: "carlos.m",
      password: "Password123!",
      role: "worker",
    });
    await seedUser({
      fullName: "Rosa Paredes",
      username: "rosa.p",
      password: "Password123!",
      role: "worker",
    });

    const loginA = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.30" },
        body: { username: "carlos.m", password: "Password123!", deviceLabel: "Phone A" },
      }),
    );
    const sessionA = (await loginA.json()) as { accessToken: string; refreshToken: string };

    const loginB = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.31" },
        body: { username: "carlos.m", password: "Password123!", deviceLabel: "Phone B" },
      }),
    );
    const sessionB = (await loginB.json()) as { accessToken: string; refreshToken: string };

    const loginRosa = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.35" },
        body: { username: "rosa.p", password: "Password123!" },
      }),
    );
    const rosaSession = (await loginRosa.json()) as { accessToken: string; refreshToken: string };

    // Cross-user logout IDOR: Rosa cannot revoke Carlos's refresh token
    const crossLogout = await app.fetch(
      makeJsonRequest("/api/v1/auth/logout", {
        method: "POST",
        token: rosaSession.accessToken,
        body: { refreshToken: sessionA.refreshToken },
      }),
    );
    expect(crossLogout.status).toBe(200);
    expect(((await crossLogout.json()) as { revokedCount: number }).revokedCount).toBe(0);

    // Single-device logout on A revokes A and leaves B genuinely usable (proved via refresh!)
    const logoutA = await app.fetch(
      makeJsonRequest("/api/v1/auth/logout", {
        method: "POST",
        token: sessionA.accessToken,
        body: { refreshToken: sessionA.refreshToken },
      }),
    );
    expect(logoutA.status).toBe(200);
    expect(((await logoutA.json()) as { revokedCount: number }).revokedCount).toBe(1);

    const refreshA = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.30" },
        body: { refreshToken: sessionA.refreshToken },
      }),
    );
    expect(refreshA.status).toBe(401);
    expect(((await refreshA.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );

    // Proof that B survived single-device logout on A
    const refreshBAlive = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.31" },
        body: { refreshToken: sessionB.refreshToken },
      }),
    );
    expect(refreshBAlive.status).toBe(200);
    const sessionB2 = (await refreshBAlive.json()) as { refreshToken: string };

    // Login on C, then revoke ALL devices
    const loginC = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.32" },
        body: { username: "carlos.m", password: "Password123!", deviceLabel: "Phone C" },
      }),
    );
    const sessionC = (await loginC.json()) as { accessToken: string; refreshToken: string };

    const logoutAll = await app.fetch(
      makeJsonRequest("/api/v1/auth/logout", {
        method: "POST",
        token: sessionC.accessToken,
        body: { allDevices: true },
      }),
    );
    expect(logoutAll.status).toBe(200);
    expect(((await logoutAll.json()) as { revokedCount: number }).revokedCount).toBe(2);

    const refreshBDead = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "203.0.113.31" },
        body: { refreshToken: sessionB2.refreshToken },
      }),
    );
    expect(refreshBDead.status).toBe(401);
    expect(((await refreshBDead.json()) as { error: { code: string } }).error.code).toBe(
      "INVALID_REFRESH_TOKEN",
    );
  });

  test("enforces account limit (8), reset-on-success, window recovery, IP limit (20), refresh limit (40), and trustProxy=false", async () => {
    await seedUser({
      fullName: "Carlos Mendoza",
      username: "carlos.m",
      password: "Password123!",
      role: "worker",
    });

    // 7 failed logins then 1 valid login resets the account bucket
    for (let i = 0; i < 7; i += 1) {
      const res = await app.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: { "X-Real-IP": "198.51.100.5" },
          body: { username: "carlos.m", password: "wrong-password" },
        }),
      );
      expect(res.status).toBe(401);
    }
    const successRes = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.5" },
        body: { username: "carlos.m", password: "Password123!" },
      }),
    );
    expect(successRes.status).toBe(200);

    // Account bucket was reset: another bad attempt on same IP/account gets 401 (not 429)
    const afterReset = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.5" },
        body: { username: "carlos.m", password: "wrong-password" },
      }),
    );
    expect(afterReset.status).toBe(401);

    // Account limit (8 failures) blocks 9th attempt with 429 RATE_LIMITED, then recovers after 15 min
    for (let i = 0; i < 8; i += 1) {
      const r = await app.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: { "X-Real-IP": "198.51.100.6" },
          body: { username: "carlos.m", password: "wrong-password" },
        }),
      );
      expect(r.status).toBe(401);
    }
    const acctBlocked = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.6" },
        body: { username: "carlos.m", password: "Password123!" },
      }),
    );
    expect(acctBlocked.status).toBe(429);
    expect(((await acctBlocked.json()) as { error: { code: string } }).error.code).toBe("RATE_LIMITED");
    expect(Number(acctBlocked.headers.get("Retry-After"))).toBeGreaterThan(0);

    // Advance 15m + 1s -> window recovers
    clock.advanceSeconds(15 * 60 + 1);
    const recovered = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.6" },
        body: { username: "carlos.m", password: "Password123!" },
      }),
    );
    expect(recovered.status).toBe(200);

    // IP-wide limit (20 attempts across distinct usernames from one IP)
    for (let i = 0; i < 20; i += 1) {
      const r = await app.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: { "X-Real-IP": "198.51.100.7" },
          body: { username: `spray.user${i}`, password: "wrong-password" },
        }),
      );
      expect(r.status).toBe(401);
    }
    const ipBlocked = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.7" },
        body: { username: "carlos.m", password: "Password123!" },
      }),
    );
    expect(ipBlocked.status).toBe(429);
    expect(((await ipBlocked.json()) as { error: { code: string } }).error.code).toBe("RATE_LIMITED");

    // Refresh endpoint rate limit (40 per IP per 15m)
    for (let i = 0; i < 40; i += 1) {
      const r = await app.fetch(
        makeJsonRequest("/api/v1/auth/refresh", {
          method: "POST",
          headers: { "X-Real-IP": "198.51.100.8" },
          body: { refreshToken: "nonexistent-refresh-token-value" },
        }),
      );
      expect(r.status).toBe(401);
    }
    const refreshBlocked = await app.fetch(
      makeJsonRequest("/api/v1/auth/refresh", {
        method: "POST",
        headers: { "X-Real-IP": "198.51.100.8" },
        body: { refreshToken: "nonexistent-refresh-token-value" },
      }),
    );
    expect(refreshBlocked.status).toBe(429);
    expect(((await refreshBlocked.json()) as { error: { code: string } }).error.code).toBe("RATE_LIMITED");

    // trustProxy: false ignores spoofed X-Real-IP / CF-Connecting-IP and keys strictly on socketIp
    const untrustedProxyApp = createTestApp(db, clock, { trustProxy: false });
    for (let i = 0; i < 8; i += 1) {
      const r = await untrustedProxyApp.fetch(
        makeJsonRequest("/api/v1/auth/login", {
          method: "POST",
          headers: {
            "CF-Connecting-IP": `203.0.113.${100 + i}`,
            "X-Real-IP": `203.0.113.${150 + i}`,
          },
          body: { username: "carlos.m", password: "wrong-password" },
        }),
        "10.20.30.40",
      );
      expect(r.status).toBe(401);
    }
    const spoofBlocked = await untrustedProxyApp.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        headers: { "CF-Connecting-IP": "203.0.113.250" },
        body: { username: "carlos.m", password: "Password123!" },
      }),
      "10.20.30.40",
    );
    expect(spoofBlocked.status).toBe(429);
  });

  test("rejects oversized request bodies (413), malformed JSON (400), extra strict keys (400), and unknown routes (404)", async () => {
    const oversized = "x".repeat(40_000);
    const res413 = await app.fetch(
      new Request("http://127.0.0.1:8000/api/v1/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username: "carlos.m", password: oversized }),
      }),
    );
    expect(res413.status).toBe(413);
    expect(((await res413.json()) as { error: { code: string } }).error.code).toBe("PAYLOAD_TOO_LARGE");

    const badJson = await app.fetch(
      new Request("http://127.0.0.1:8000/api/v1/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: "{not-valid-json",
      }),
    );
    expect(badJson.status).toBe(400);
    expect(((await badJson.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");

    const extraProp = await app.fetch(
      makeJsonRequest("/api/v1/auth/login", {
        method: "POST",
        body: { username: "carlos.m", password: "Password123!", role: "superadmin" },
      }),
    );
    expect(extraProp.status).toBe(400);
    expect(((await extraProp.json()) as { error: { code: string } }).error.code).toBe("VALIDATION_ERROR");

    const unknownRoute = await app.fetch(makeJsonRequest("/api/v1/unknown"));
    expect(unknownRoute.status).toBe(404);
    expect(((await unknownRoute.json()) as { error: { code: string } }).error.code).toBe("NOT_FOUND");
  });
});
