import { describe, expect, test } from "bun:test";
import {
  assertMonthFilterAllowed,
  assertWorkDateMutable,
  getMonthDateBounds,
  parseIsoWorkDate,
} from "../../src/modules/work-entries/domain/work-date";
import { TimezoneClock, type Clock } from "../../src/shared/domain/clock";
import { AppError, type ErrorCode } from "../../src/shared/domain/errors";

function makeFixedClock(todayIso: string): Clock {
  const [y, m] = todayIso.split("-").map(Number);
  return {
    now: () => new Date(`${todayIso}T18:00:00Z`),
    todayIso: () => todayIso,
    currentYearMonth: () => ({ year: y!, month: m! }),
  };
}

class FrozenTimezoneClock extends TimezoneClock {
  constructor(private readonly fixedDate: Date) {
    super("America/Guayaquil");
  }
  override now(): Date {
    return this.fixedDate;
  }
}

function expectAppError(fn: () => unknown, code: ErrorCode, statusCode: number): void {
  try {
    fn();
  } catch (err) {
    expect(err).toBeInstanceOf(AppError);
    expect((err as AppError).code).toBe(code);
    expect((err as AppError).statusCode).toBe(statusCode);
    return;
  }
  throw new Error(`Expected AppError(${code}, ${statusCode})`);
}

describe("work-date and month policy rules", () => {
  test("validates strict YYYY-MM-DD real calendar dates, leap years, century non-leap, and year bounds", () => {
    expect(parseIsoWorkDate("2024-02-29")).toEqual({
      iso: "2024-02-29",
      year: 2024,
      month: 2,
      day: 29,
    });
    expect(parseIsoWorkDate("2020-01-01")).toEqual({
      iso: "2020-01-01",
      year: 2020,
      month: 1,
      day: 1,
    });

    for (const invalidDate of [
      "2026-02-29",
      "2100-02-29",
      "2026-04-31",
      "14/12/2026",
      "2026-13-01",
      "2019-12-31",
      "2101-01-01",
    ]) {
      expectAppError(() => parseIsoWorkDate(invalidDate), "INVALID_WORK_DATE", 400);
    }
  });

  test("worker can mutate current month up to today, but not past months or future dates", () => {
    const clock = makeFixedClock("2026-12-15");

    expect(() => assertWorkDateMutable("2026-12-15", "worker", clock)).not.toThrow();
    expect(() => assertWorkDateMutable("2026-12-01", "worker", clock)).not.toThrow();

    expectAppError(() => assertWorkDateMutable("2026-11-30", "worker", clock), "PAST_MONTH_LOCKED", 403);
    expectAppError(
      () => assertWorkDateMutable("2026-12-16", "worker", clock),
      "FUTURE_DATE_NOT_ALLOWED",
      422,
    );
  });

  test("month boundary on day 1 immediately locks previous day for worker", () => {
    const firstOfMonth = makeFixedClock("2026-12-01");
    expect(() => assertWorkDateMutable("2026-12-01", "worker", firstOfMonth)).not.toThrow();
    expectAppError(
      () => assertWorkDateMutable("2026-11-30", "worker", firstOfMonth),
      "PAST_MONTH_LOCKED",
      403,
    );
  });

  test("superadmin can mutate past months and current month up to today, never future dates", () => {
    const clock = makeFixedClock("2026-12-15");
    expect(() => assertWorkDateMutable("2025-08-10", "superadmin", clock)).not.toThrow();
    expect(() => assertWorkDateMutable("2026-11-30", "superadmin", clock)).not.toThrow();
    expect(() => assertWorkDateMutable("2026-12-15", "superadmin", clock)).not.toThrow();

    expectAppError(
      () => assertWorkDateMutable("2026-12-16", "superadmin", clock),
      "FUTURE_DATE_NOT_ALLOWED",
      422,
    );
  });

  test("month filter allows past and current months, distinguishes future month 422 vs invalid month 400", () => {
    const clock = makeFixedClock("2026-11-15");
    expect(() => assertMonthFilterAllowed(2026, 11, clock)).not.toThrow();
    expect(() => assertMonthFilterAllowed(2026, 10, clock)).not.toThrow();
    expect(() => assertMonthFilterAllowed(2025, 1, clock)).not.toThrow();

    // Same-year future month and next-year future month -> 422 FUTURE_DATE_NOT_ALLOWED
    expectAppError(() => assertMonthFilterAllowed(2026, 12, clock), "FUTURE_DATE_NOT_ALLOWED", 422);
    expectAppError(() => assertMonthFilterAllowed(2027, 1, clock), "FUTURE_DATE_NOT_ALLOWED", 422);

    // Malformed / out-of-range year or month -> 400 VALIDATION_ERROR
    expectAppError(() => assertMonthFilterAllowed(2026, 0, clock), "VALIDATION_ERROR", 400);
    expectAppError(() => assertMonthFilterAllowed(2026, 13, clock), "VALIDATION_ERROR", 400);
    expectAppError(() => assertMonthFilterAllowed(2019, 12, clock), "VALIDATION_ERROR", 400);
  });

  test("computes half-open month bounds including December year rollover", () => {
    expect(getMonthDateBounds(2026, 11)).toEqual({
      startIso: "2026-11-01",
      endExclusiveIso: "2026-12-01",
    });
    expect(getMonthDateBounds(2026, 12)).toEqual({
      startIso: "2026-12-01",
      endExclusiveIso: "2027-01-01",
    });
  });

  test("TimezoneClock enforces America/Guayaquil (-05:00) month rollover accurately", () => {
    // 2026-12-01 02:00 UTC is 2026-11-30 21:00 local: November still mutable, Dec 1 is future!
    const beforeLocalMidnight = new FrozenTimezoneClock(new Date("2026-12-01T02:00:00Z"));
    expect(beforeLocalMidnight.todayIso()).toBe("2026-11-30");
    expect(beforeLocalMidnight.currentYearMonth()).toEqual({ year: 2026, month: 11 });
    expect(() => assertWorkDateMutable("2026-11-30", "worker", beforeLocalMidnight)).not.toThrow();
    expectAppError(
      () => assertWorkDateMutable("2026-12-01", "worker", beforeLocalMidnight),
      "FUTURE_DATE_NOT_ALLOWED",
      422,
    );

    // 2026-12-01 05:00 UTC is 2026-12-01 00:00 local: November immediately locked, Dec 1 mutable!
    const atLocalMidnight = new FrozenTimezoneClock(new Date("2026-12-01T05:00:00Z"));
    expect(atLocalMidnight.todayIso()).toBe("2026-12-01");
    expect(atLocalMidnight.currentYearMonth()).toEqual({ year: 2026, month: 12 });
    expect(() => assertWorkDateMutable("2026-12-01", "worker", atLocalMidnight)).not.toThrow();
    expectAppError(
      () => assertWorkDateMutable("2026-11-30", "worker", atLocalMidnight),
      "PAST_MONTH_LOCKED",
      403,
    );
  });
});
