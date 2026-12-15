import { ZodError } from "zod";
import { AppError, isAppError } from "../../domain/errors";
import type { Logger } from "../logger";

const BASE_SECURITY_HEADERS: Record<string, string> = {
  "X-Content-Type-Options": "nosniff",
  "X-Frame-Options": "DENY",
  "Cache-Control": "no-store",
  "Referrer-Policy": "no-referrer",
};

export function jsonResponse(
  body: unknown,
  status = 200,
  extraHeaders: Record<string, string> = {},
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...BASE_SECURITY_HEADERS,
      ...extraHeaders,
    },
  });
}

export function noContentResponse(extraHeaders: Record<string, string> = {}): Response {
  return new Response(null, {
    status: 204,
    headers: {
      ...BASE_SECURITY_HEADERS,
      ...extraHeaders,
    },
  });
}

export function errorToResponse(
  error: unknown,
  requestId: string,
  logger: Logger,
): Response {
  if (error instanceof ZodError) {
    return jsonResponse(
      {
        error: {
          code: "VALIDATION_ERROR",
          message: "Request payload failed schema validation",
          issues: error.issues.map((i) => ({
            path: i.path.join("."),
            message: i.message,
          })),
        },
        requestId,
      },
      400,
      { "X-Request-Id": requestId },
    );
  }

  if (isAppError(error)) {
    const extraHeaders: Record<string, string> = { "X-Request-Id": requestId };
    if (error.code === "RATE_LIMITED" && typeof error.details?.retryAfterSeconds === "number") {
      extraHeaders["Retry-After"] = String(error.details.retryAfterSeconds);
    }
    return jsonResponse(
      {
        error: {
          code: error.code,
          message: error.message,
          ...(error.details ? { details: error.details } : {}),
        },
        requestId,
      },
      error.statusCode,
      extraHeaders,
    );
  }

  logger.error("unhandled_http_error", { requestId, error });
  return jsonResponse(
    {
      error: {
        code: "INTERNAL_ERROR",
        message: "Internal server error",
      },
      requestId,
    },
    500,
    { "X-Request-Id": requestId },
  );
}

export function notFoundRouteResponse(requestId: string): Response {
  return jsonResponse(
    {
      error: {
        code: "NOT_FOUND",
        message: "Route not found",
      },
      requestId,
    },
    404,
    { "X-Request-Id": requestId },
  );
}

export { AppError };
