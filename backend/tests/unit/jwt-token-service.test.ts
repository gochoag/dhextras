import { describe, expect, test } from "bun:test";
import { JwtTokenService } from "../../src/modules/auth/infrastructure/jwt-token-service";
import { AppError } from "../../src/shared/domain/errors";
import {
  decodePathParam,
  extractClientIp,
} from "../../src/shared/infrastructure/http/middleware";
import { FakeClock, TEST_JWT_SECRET } from "../integration/helpers/test-harness";

function toBase64Url(text: string): string {
  return btoa(text).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

async function expectUnauthorized(promise: Promise<unknown>): Promise<void> {
  try {
    await promise;
  } catch (err) {
    expect(err).toBeInstanceOf(AppError);
    expect((err as AppError).code).toBe("UNAUTHORIZED");
    expect((err as AppError).statusCode).toBe(401);
    return;
  }
  throw new Error("Expected UNAUTHORIZED AppError");
}

describe("JwtTokenService security and HTTP middleware helpers", () => {
  test("rejects alg:none, RS256, null/array headers, wrong secret, role tampering, and exact expiry boundary", async () => {
    const clock = new FakeClock("2026-12-15T18:30:00-05:00");
    const service = new JwtTokenService(TEST_JWT_SECRET, 900, 30, clock);
    const otherSecretService = new JwtTokenService("another-different-secret-key-32-chars-minimum", 900, 30, clock);

    const validToken = await service.signAccessToken({
      id: "11111111-1111-4111-8111-111111111111",
      username: "worker.field1",
      role: "worker",
    });

    const verified = await service.verifyAccessToken(validToken);
    expect(verified.role).toBe("worker");

    // alg: none unsigned token
    const algNone = `${toBase64Url('{"alg":"none","typ":"JWT"}')}.${toBase64Url('{"sub":"1","username":"u","role":"superadmin","iat":1,"exp":9999999999,"jti":"1"}')}.`;
    await expectUnauthorized(service.verifyAccessToken(algNone));

    // alg: RS256
    const algRs256 = `${toBase64Url('{"alg":"RS256","typ":"JWT"}')}.${toBase64Url('{"sub":"1"}')}.sig`;
    await expectUnauthorized(service.verifyAccessToken(algRs256));

    // Attacker-controlled null or array JSON header (must return 401, never throw TypeError 500)
    await expectUnauthorized(service.verifyAccessToken(`${toBase64Url("null")}.${toBase64Url("{}")}.sig`));
    await expectUnauthorized(service.verifyAccessToken(`${toBase64Url("[]")}.${toBase64Url("{}")}.sig`));

    // Malformed segment counts
    await expectUnauthorized(service.verifyAccessToken("only-one-part"));
    await expectUnauthorized(service.verifyAccessToken("a.b.c.d"));

    // Payload role escalation tampering (worker -> superadmin) fails signature check
    const [hdr, pay, sig] = validToken.split(".");
    const escalatedPayload = toBase64Url(
      JSON.stringify({ ...verified, role: "superadmin" }),
    );
    await expectUnauthorized(service.verifyAccessToken(`${hdr}.${escalatedPayload}.${sig}`));

    // Signed with different secret
    const wrongSecretToken = await otherSecretService.signAccessToken({
      id: "11111111-1111-4111-8111-111111111111",
      username: "worker.field1",
      role: "superadmin",
    });
    await expectUnauthorized(service.verifyAccessToken(wrongSecretToken));

    // Exact expiry boundary (exp === nowSeconds must be rejected)
    clock.advanceSeconds(900);
    await expectUnauthorized(service.verifyAccessToken(validToken));
  });

  test("extractClientIp honors CF-Connecting-IP/X-Real-IP only when trustProxy is true and never trusts X-Forwarded-For", () => {
    const reqWithAll = new Request("http://127.0.0.1:8000/api/v1/auth/login", {
      headers: {
        "CF-Connecting-IP": "198.51.100.77",
        "X-Real-IP": "198.51.100.88",
        "X-Forwarded-For": "203.0.113.1, 10.0.0.1",
      },
    });
    expect(extractClientIp(reqWithAll, true, "127.0.0.1")).toBe("198.51.100.77");
    expect(extractClientIp(reqWithAll, false, "10.0.0.9")).toBe("10.0.0.9");

    // Leftmost X-Forwarded-For alone must NOT spoof IP even when trustProxy is true
    const xffOnly = new Request("http://127.0.0.1:8000/api/v1/auth/login", {
      headers: { "X-Forwarded-For": "203.0.113.99" },
    });
    expect(extractClientIp(xffOnly, true, "10.0.0.5")).toBe("10.0.0.5");
  });

  test("decodePathParam rejects malformed percent-encoding with 400 VALIDATION_ERROR", () => {
    expect(decodePathParam("abc%20123")).toBe("abc 123");
    try {
      decodePathParam("%ZZ");
      throw new Error("Expected VALIDATION_ERROR");
    } catch (err) {
      expect(err).toBeInstanceOf(AppError);
      expect((err as AppError).code).toBe("VALIDATION_ERROR");
      expect((err as AppError).statusCode).toBe(400);
    }
  });
});
