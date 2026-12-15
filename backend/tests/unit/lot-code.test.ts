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
  test("accepts valid uppercase and trimmed lowercase codes from A01 to Z99", () => {
    expect(parseLotCode("A01")).toBe("A01");
    expect(parseLotCode("z99")).toBe("Z99");
    expect(parseLotCode("  d12 ")).toBe("D12");
    expect(parseLotCode("M09")).toBe("M09");
    expect(parseLotCode("B10")).toBe("B10");
  });

  test("rejects 00, Ñ, single digits, three digits, and malformed strings with INVALID_LOT_CODE 400", () => {
    const invalidInputs = [
      "A00",
      "Z00",
      "Ñ01",
      "ñ15",
      "Á02",
      "A1",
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
    expect(parseLotList(["d12", "A02", "b04"])).toEqual(["D12", "A02", "B04"]);

    const dupErr = expectLotError(() => parseLotList(["A10", "a10"]));
    expect(dupErr.details?.duplicateLot).toBe("A10");

    expectLotError(() => parseLotList([]));
    expectLotError(() => parseLotList([123 as unknown as string]));
  });

  test("accepts exactly 30 unique lots and rejects 31 lots", () => {
    const exactlyThirty = Array.from({ length: 30 }, (_, i) => `A${String(i + 1).padStart(2, "0")}`);
    expect(parseLotList(exactlyThirty)).toHaveLength(30);

    const thirtyOne = Array.from({ length: 31 }, (_, i) => `A${String(i + 1).padStart(2, "0")}`);
    expectLotError(() => parseLotList(thirtyOne));
  });

  test("formats literal report string matching DD/MM/YYYY LOTE ...", () => {
    expect(formatEntryLiteral("2026-12-14", ["A10", "B20", "C02"])).toBe(
      "14/12/2026 LOTE A10-B20-C02",
    );
    expect(formatEntryLiteral("2026-01-05", ["D01"])).toBe("05/01/2026 LOTE D01");
  });
});
