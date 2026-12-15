import type { z } from "zod";
import type { AuthRepository, TokenService } from "../../../modules/auth/domain/ports";
import type { AuthUser } from "../../../modules/auth/domain/types";
import { AppError } from "../../domain/errors";

export function extractClientIp(
  request: Request,
  trustProxy: boolean,
  socketIp?: string | null,
): string {
  if (trustProxy) {
    // Only trust proxy-overwritten single-IP headers (Cloudflare + nginx); never leftmost X-Forwarded-For.
    const cfIp = request.headers.get("cf-connecting-ip")?.trim();
    if (cfIp) return cfIp;

    const realIp = request.headers.get("x-real-ip")?.trim();
    if (realIp) return realIp;
  }

  return socketIp?.trim() || "unknown";
}

export function decodePathParam(raw: string): string {
  try {
    return decodeURIComponent(raw);
  } catch {
    throw new AppError("VALIDATION_ERROR", 400, "Malformed percent-encoding in URL path");
  }
}

export async function parseJsonBody<T>(
  request: Request,
  schema: z.ZodType<T>,
  maxBodyBytes: number,
): Promise<T> {
  const declaredLength = request.headers.get("content-length");
  if (declaredLength !== null) {
    const parsedLength = Number.parseInt(declaredLength, 10);
    if (Number.isFinite(parsedLength) && parsedLength > maxBodyBytes) {
      throw new AppError("PAYLOAD_TOO_LARGE", 413, "Request payload exceeds maximum allowed size");
    }
  }

  const buffer = await request.arrayBuffer();
  if (buffer.byteLength > maxBodyBytes) {
    throw new AppError("PAYLOAD_TOO_LARGE", 413, "Request payload exceeds maximum allowed size");
  }

  const text = new TextDecoder().decode(buffer).trim();
  if (!text) {
    return schema.parse({});
  }

  let parsed: unknown;
  try {
    parsed = JSON.parse(text);
  } catch {
    throw new AppError("VALIDATION_ERROR", 400, "Malformed JSON request body");
  }

  return schema.parse(parsed);
}

export async function requireAuthenticatedUser(
  request: Request,
  tokenService: TokenService,
  authRepo: AuthRepository,
): Promise<AuthUser> {
  const authHeader = request.headers.get("authorization");
  if (!authHeader) {
    throw new AppError("UNAUTHORIZED", 401, "Missing Authorization header");
  }

  const parts = authHeader.trim().split(/\s+/);
  if (parts.length !== 2 || parts[0]?.toLowerCase() !== "bearer" || !parts[1]) {
    throw new AppError("UNAUTHORIZED", 401, "Authorization header must use Bearer token");
  }

  const claims = await tokenService.verifyAccessToken(parts[1]);
  const user = await authRepo.findUserById(claims.sub);
  if (!user) {
    throw new AppError("UNAUTHORIZED", 401, "Authenticated user no longer exists");
  }
  if (!user.isActive) {
    throw new AppError("ACCOUNT_DISABLED", 403, "User account is disabled");
  }
  return user;
}

export function requireSuperadmin(user: AuthUser): void {
  if (user.role !== "superadmin") {
    throw new AppError("FORBIDDEN", 403, "Superadmin role is required for this endpoint");
  }
}
