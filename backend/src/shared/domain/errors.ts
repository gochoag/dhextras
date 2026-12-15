export type ErrorCode =
  | "VALIDATION_ERROR"
  | "INVALID_LOT_CODE"
  | "INVALID_WORK_DATE"
  | "FUTURE_DATE_NOT_ALLOWED"
  | "PAST_MONTH_LOCKED"
  | "INVALID_CREDENTIALS"
  | "UNAUTHORIZED"
  | "INVALID_REFRESH_TOKEN"
  | "ACCOUNT_DISABLED"
  | "FORBIDDEN"
  | "NOT_FOUND"
  | "DUPLICATE_USERNAME"
  | "RATE_LIMITED"
  | "PAYLOAD_TOO_LARGE"
  | "SERVICE_UNAVAILABLE"
  | "INTERNAL_ERROR";

export class AppError extends Error {
  public readonly code: ErrorCode;
  public readonly statusCode: number;
  public readonly details?: Record<string, unknown>;

  constructor(
    code: ErrorCode,
    statusCode: number,
    message: string,
    details?: Record<string, unknown>,
  ) {
    super(message);
    this.name = "AppError";
    this.code = code;
    this.statusCode = statusCode;
    this.details = details;
  }
}

export function isAppError(error: unknown): error is AppError {
  return error instanceof AppError;
}
