import { describe, expect, test } from "bun:test";
import { BoundedMemoryRateLimiter } from "../../src/shared/infrastructure/rate-limiter";

describe("BoundedMemoryRateLimiter", () => {
  test("blocks after maxRequests within window and recovers after window expiry", () => {
    let now = 1_000_000;
    const limiter = new BoundedMemoryRateLimiter(100, () => now);

    expect(limiter.consume("ip:1.1.1.1", 2, 10_000)).toEqual({
      allowed: true,
      remaining: 1,
      retryAfterSeconds: 0,
    });
    expect(limiter.consume("ip:1.1.1.1", 2, 10_000)).toEqual({
      allowed: true,
      remaining: 0,
      retryAfterSeconds: 0,
    });

    const blocked = limiter.consume("ip:1.1.1.1", 2, 10_000);
    expect(blocked.allowed).toBe(false);
    expect(blocked.retryAfterSeconds).toBe(10);

    now += 10_001;
    const recovered = limiter.consume("ip:1.1.1.1", 2, 10_000);
    expect(recovered.allowed).toBe(true);
    expect(recovered.remaining).toBe(1);
  });

  test("purges expired buckets before evicting active buckets when at capacity", () => {
    let now = 500_000;
    const limiter = new BoundedMemoryRateLimiter(3, () => now);

    // k1 and k2 have short 5s windows; k3 has a long 60s window and consumes its 1 allowed slot.
    limiter.consume("k1", 1, 5_000);
    limiter.consume("k2", 1, 5_000);
    limiter.consume("k3", 1, 60_000);
    expect(limiter.size()).toBe(3);

    // Advance 6s so k1 and k2 expire while k3 remains active.
    now += 6_000;
    limiter.consume("k4", 1, 60_000);

    // k1 and k2 were purged, leaving only active k3 and k4 (size 2), and k3 is still blocked!
    expect(limiter.size()).toBe(2);
    expect(limiter.consume("k3", 1, 60_000).allowed).toBe(false);
  });

  test("evicts least-recently-used key when all buckets are active and at capacity", () => {
    const now = 500_000;
    const limiter = new BoundedMemoryRateLimiter(3, () => now);

    // Fill all 3 buckets to their limit (1/1).
    expect(limiter.consume("k1", 1, 60_000).allowed).toBe(true);
    expect(limiter.consume("k2", 1, 60_000).allowed).toBe(true);
    expect(limiter.consume("k3", 1, 60_000).allowed).toBe(true);

    // Touch k1 so k1 becomes most-recently-used and k2 becomes least-recently-used.
    expect(limiter.consume("k1", 1, 60_000).allowed).toBe(false);

    // Adding k4 must evict LRU key k2 while preserving k1 and k3.
    expect(limiter.consume("k4", 1, 60_000).allowed).toBe(true);
    expect(limiter.size()).toBe(3);

    // k1 and k3 are still blocked; k2 was evicted so it is allowed again.
    expect(limiter.consume("k1", 1, 60_000).allowed).toBe(false);
    expect(limiter.consume("k3", 1, 60_000).allowed).toBe(false);
    expect(limiter.consume("k2", 1, 60_000).allowed).toBe(true);

    limiter.reset("k2");
    expect(limiter.size()).toBe(2);
  });
});
