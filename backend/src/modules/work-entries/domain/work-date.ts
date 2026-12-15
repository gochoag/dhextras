import type { Clock } from "../../../shared/domain/clock";
import { AppError } from "../../../shared/domain/errors";
import type { UserRole } from "../../auth/domain/types";

const ISO_DATE_REGEX = /^(\d{4})-(\d{2})-(\d{2})$/;

export function parseIsoWorkDate(raw: string): { iso: string; year: number; month: number; day: number } {
  const trimmed = raw.trim();
  const match = ISO_DATE_REGEX.exec(trimmed);
  if (!match) {
    throw new AppError("INVALID_WORK_DATE", 400, "Work date must use YYYY-MM-DD format");
  }

  const year = Number.parseInt(match[1]!, 10);
  const month = Number.parseInt(match[2]!, 10);
  const day = Number.parseInt(match[3]!, 10);

  if (year < 2020 || year > 2100 || month < 1 || month > 12 || day < 1 || day > 31) {
    throw new AppError("INVALID_WORK_DATE", 400, "Work date is out of valid calendar range");
  }

  const check = new Date(Date.UTC(year, month - 1, day));
  if (
    check.getUTCFullYear() !== year ||
    check.getUTCMonth() !== month - 1 ||
    check.getUTCDate() !== day
  ) {
    throw new AppError("INVALID_WORK_DATE", 400, "Work date does not exist on the calendar");
  }

  return { iso: trimmed, year, month, day };
}

export function assertWorkDateMutable(workDateIso: string, role: UserRole, clock: Clock): void {
  const parsed = parseIsoWorkDate(workDateIso);
  const todayIso = clock.todayIso();

  if (parsed.iso > todayIso) {
    throw new AppError("FUTURE_DATE_NOT_ALLOWED", 422, "Future work dates cannot be recorded");
  }

  if (role === "worker") {
    const current = clock.currentYearMonth();
    if (parsed.year !== current.year || parsed.month !== current.month) {
      throw new AppError(
        "PAST_MONTH_LOCKED",
        403,
        "Workers can only modify entries within the current month",
      );
    }
  }
}

export function assertMonthFilterAllowed(year: number, month: number, clock: Clock): void {
  if (!Number.isInteger(year) || year < 2020 || year > 2100 || !Number.isInteger(month) || month < 1 || month > 12) {
    throw new AppError("VALIDATION_ERROR", 400, "Invalid year or month filter");
  }

  const current = clock.currentYearMonth();
  if (year > current.year || (year === current.year && month > current.month)) {
    throw new AppError("FUTURE_DATE_NOT_ALLOWED", 422, "Future months cannot be queried");
  }
}

export function getMonthDateBounds(year: number, month: number): { startIso: string; endExclusiveIso: string } {
  const startMonth = String(month).padStart(2, "0");
  const nextYear = month === 12 ? year + 1 : year;
  const nextMonth = String(month === 12 ? 1 : month + 1).padStart(2, "0");
  return {
    startIso: `${year}-${startMonth}-01`,
    endExclusiveIso: `${nextYear}-${nextMonth}-01`,
  };
}
