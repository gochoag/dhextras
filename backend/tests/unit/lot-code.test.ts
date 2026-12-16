import { describe, expect, test } from "bun:test";
import {
  formatEntryLiteral,
  parseLotCode,
  parseLotList,
} from "../../src/modules/work-entries/domain/lot-code";
import { AppError } from "../../src/shared/domain/errors";

function expectLotError(fn: () => unknown): AppError {
  try {
    fn();
  } catch (err) {
    expect(err).toBeInstanceOf(AppError);
    const appErr = err as AppError;
    expect(appErr.code).toBe("INVALID_LOT_CODE");
    expect(appErr.statusCode).toBe(400);
    return appErr;
  }
  throw new Error("Expected INVALID_LOT_CODE AppError");
}

describe("lot-code domain rules", () => {
  test("accepts valid uppercase and trimmed lowercase codes from A1 to Z99 without leading zeros", () => {
    expect(parseLotCode("A1")).toBe("A1");
    expect(parseLotCode("a4")).toBe("A4");
    expect(parseLotCode("A5")).toBe("A5");
    expect(parseLotCode("  d12 ")).toBe("D12");
    expect(parseLotCode("M9")).toBe("M9");
    expect(parseLotCode("B10")).toBe("B10");
    expect(parseLotCode("z99")).toBe("Z99");
  });

  test("rejects zero, leading zeros, N-tilde, three digits, and malformed strings with INVALID_LOT_CODE 400", () => {
    const invalidInputs = [
      "A0",
      "A00",
      "A01",
      "A05",
      "Z09",
      "Z00",
      "\u00D11",
      "\u00F115",
      "\u00C12",
      "A100",
      "12A",
      "AA1",
      "",
      "   ",
      "A-10",
    ];

    for (const raw of invalidInputs) {
      expectLotError(() => parseLotCode(raw));
    }
  });

  test("preserves insertion order and rejects duplicates, empty lists, and non-strings", () => {
    expect(parseLotList(["d12", "A2", "b4"])).toEqual(["D12", "A2", "B4"]);

    const dupErr = expectLotError(() => parseLotList(["A10", "a10"]));
    expect(dupErr.details?.duplicateLot).toBe("A10");

    expectLotError(() => parseLotList([]));
    expectLotError(() => parseLotList([123 as unknown as string]));
  });

  test("accepts exactly 30 unique lots and rejects 31 lots", () => {
    const exactlyThirty = Array.from({ length: 30 }, (_, i) => `A${i + 1}`);
    expect(parseLotList(exactlyThirty)).toHaveLength(30);

    const thirtyOne = Array.from({ length: 31 }, (_, i) => `A${i + 1}`);
    expectLotError(() => parseLotList(thirtyOne));
  });

  test("formats literal report string using 'y' separator matching DD/MM/YYYY LOTE ...", () => {
    expect(formatEntryLiteral("2026-12-14", ["A1", "B5", "C15"])).toBe(
      "14/12/2026 LOTE A1 y B5 y C15",
    );
    expect(formatEntryLiteral("2026-01-05", ["D1"])).toBe("05/01/2026 LOTE D1");
  });
});
