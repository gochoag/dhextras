import { AppError } from "../../../shared/domain/errors";
import type { UserRole } from "../../auth/domain/types";

const USERNAME_REGEX = /^[a-z0-9._-]{3,40}$/;

export interface WorkerSummary {
  readonly id: string;
  readonly fullName: string;
  readonly username: string;
  readonly role: UserRole;
  readonly isActive: boolean;
  readonly hoursEntryCount: number;
  readonly daysEntryCount: number;
  readonly createdAt: string;
}

export function normalizeFullName(raw: string): string {
  const cleaned = raw.trim().replace(/\s+/g, " ");
  if (cleaned.length < 3 || cleaned.length > 120) {
    throw new AppError("VALIDATION_ERROR", 400, "Full name must be between 3 and 120 characters");
  }
  return cleaned;
}

export function normalizeUsername(raw: string): string {
  const normalized = raw.trim().toLowerCase();
  if (!USERNAME_REGEX.test(normalized)) {
    throw new AppError(
      "VALIDATION_ERROR",
      400,
      "Username must be 3 to 40 characters using lowercase letters, numbers, dots, underscores, or hyphens",
    );
  }
  return normalized;
}

export function validatePassword(raw: string): string {
  if (raw.length < 6 || raw.length > 128) {
    throw new AppError("VALIDATION_ERROR", 400, "Password must be between 6 and 128 characters");
  }
  return raw;
}
