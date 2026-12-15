import { describe, expect, test } from "bun:test";
import {
  normalizeFullName,
  normalizeUsername,
  validatePassword,
} from "../../src/modules/users/domain/user";
import { AppError } from "../../src/shared/domain/errors";

function expectValidationError(fn: () => unknown): void {
  try {
    fn();
  } catch (err) {
    expect(err).toBeInstanceOf(AppError);
    expect((err as AppError).code).toBe("VALIDATION_ERROR");
    expect((err as AppError).statusCode).toBe(400);
    return;
  }
  throw new Error("Expected VALIDATION_ERROR");
}

describe("user domain validation", () => {
  test("normalizes full names and rejects whitespace-only, <3, and >120 chars", () => {
    expect(normalizeFullName("  Carlos   Mendoza  ")).toBe("Carlos Mendoza");
    expect(normalizeFullName("Ana")).toBe("Ana");
    expect(normalizeFullName("A".repeat(120))).toHaveLength(120);

    expectValidationError(() => normalizeFullName("   "));
    expectValidationError(() => normalizeFullName("Al"));
    expectValidationError(() => normalizeFullName("A".repeat(121)));
  });

  test("normalizes usernames to lowercase and rejects invalid characters and lengths", () => {
    expect(normalizeUsername("  Worker.Field_1-a ")).toBe("worker.field_1-a");
    expect(normalizeUsername("abc")).toBe("abc");
    expect(normalizeUsername("a".repeat(40))).toHaveLength(40);

    for (const bad of ["ab", "a".repeat(41), "user@mail.com", "two words", "peña12", "user/1"]) {
      expectValidationError(() => normalizeUsername(bad));
    }
  });

  test("validates password length bounds 6..128", () => {
    expect(validatePassword("123456")).toBe("123456");
    expect(validatePassword("p".repeat(128))).toHaveLength(128);

    expectValidationError(() => validatePassword("12345"));
    expectValidationError(() => validatePassword("p".repeat(129)));
  });
});
