import { z } from "zod";
import { AppError } from "../../../shared/domain/errors";
import {
  decodePathParam,
  parseJsonBody,
  requireAuthenticatedUser,
  requireSuperadmin,
} from "../../../shared/infrastructure/http/middleware";
import { jsonResponse } from "../../../shared/infrastructure/http/response";
import type { AuthRepository, TokenService } from "../../auth/domain/ports";
import type {
  CreateWorkerUseCase,
  ListWorkersUseCase,
  ResetWorkerPasswordUseCase,
} from "../application/worker-use-cases";

const CreateWorkerBodySchema = z
  .object({
    fullName: z.string().min(3).max(120),
    username: z.string().min(3).max(40),
    password: z.string().min(6).max(128),
  })
  .strict();

const ResetPasswordBodySchema = z
  .object({
    newPassword: z.string().min(6).max(128),
  })
  .strict();

const RESET_PASSWORD_PATH_REGEX = /^\/api\/v1\/admin\/workers\/([^/]+)\/reset-password$/;

function parseOptionalInt(raw: string | null, name: string): number | undefined {
  if (raw === null || raw.trim() === "") return undefined;
  if (!/^\d+$/.test(raw.trim())) {
    throw new AppError("VALIDATION_ERROR", 400, `Query parameter ${name} must be a non-negative integer`);
  }
  return Number.parseInt(raw.trim(), 10);
}

export interface UserRoutesDeps {
  readonly createWorkerUseCase: CreateWorkerUseCase;
  readonly listWorkersUseCase: ListWorkersUseCase;
  readonly resetWorkerPasswordUseCase: ResetWorkerPasswordUseCase;
  readonly authRepo: AuthRepository;
  readonly tokenService: TokenService;
  readonly maxBodyBytes: number;
}

export async function handleUserRoutes(
  request: Request,
  url: URL,
  requestId: string,
  deps: UserRoutesDeps,
): Promise<Response | null> {
  if (url.pathname === "/api/v1/admin/workers" && request.method === "GET") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    requireSuperadmin(user);
    const search = url.searchParams.get("search") ?? undefined;
    const limit = parseOptionalInt(url.searchParams.get("limit"), "limit");
    const offset = parseOptionalInt(url.searchParams.get("offset"), "offset");
    const result = await deps.listWorkersUseCase.execute({ search, limit, offset });
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  if (url.pathname === "/api/v1/admin/workers" && request.method === "POST") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    requireSuperadmin(user);
    const body = await parseJsonBody(request, CreateWorkerBodySchema, deps.maxBodyBytes);
    const worker = await deps.createWorkerUseCase.execute(body);
    return jsonResponse({ worker }, 201, { "X-Request-Id": requestId });
  }

  const resetMatch = RESET_PASSWORD_PATH_REGEX.exec(url.pathname);
  if (resetMatch && request.method === "POST") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    requireSuperadmin(user);
    const workerId = decodePathParam(resetMatch[1]!);
    const body = await parseJsonBody(request, ResetPasswordBodySchema, deps.maxBodyBytes);
    const result = await deps.resetWorkerPasswordUseCase.execute({
      workerId,
      newPassword: body.newPassword,
    });
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  return null;
}
