import { z } from "zod";
import { AppError } from "../../../shared/domain/errors";
import {
  decodePathParam,
  parseJsonBody,
  requireAuthenticatedUser,
} from "../../../shared/infrastructure/http/middleware";
import { jsonResponse, noContentResponse } from "../../../shared/infrastructure/http/response";
import type { AuthRepository, TokenService } from "../../auth/domain/ports";
import type {
  DeleteWorkEntryUseCase,
  ListWorkEntriesUseCase,
  UpsertWorkEntryUseCase,
} from "../application/work-entry-use-cases";
import type { EntryType } from "../domain/work-entry";

const UpsertWorkEntryBodySchema = z
  .object({
    targetUserId: z.string().min(1).max(64).optional(),
    entryType: z.enum(["hours", "days"]),
    workDate: z.string().min(10).max(10),
    lots: z.array(z.string().min(1).max(10)).min(1).max(30),
  })
  .strict();

const DELETE_ENTRY_PATH_REGEX = /^\/api\/v1\/work-entries\/([^/]+)$/;

function parseOptionalInt(raw: string | null, name: string): number | undefined {
  if (raw === null || raw.trim() === "") return undefined;
  if (!/^\d+$/.test(raw.trim())) {
    throw new AppError("VALIDATION_ERROR", 400, `Query parameter ${name} must be a non-negative integer`);
  }
  return Number.parseInt(raw.trim(), 10);
}

function parseOptionalEntryType(raw: string | null): EntryType | undefined {
  if (raw === null || raw.trim() === "") return undefined;
  const val = raw.trim().toLowerCase();
  if (val === "hours" || val === "days") return val;
  throw new AppError("VALIDATION_ERROR", 400, "Query parameter entryType must be 'hours' or 'days'");
}

export interface WorkEntryRoutesDeps {
  readonly listWorkEntriesUseCase: ListWorkEntriesUseCase;
  readonly upsertWorkEntryUseCase: UpsertWorkEntryUseCase;
  readonly deleteWorkEntryUseCase: DeleteWorkEntryUseCase;
  readonly authRepo: AuthRepository;
  readonly tokenService: TokenService;
  readonly maxBodyBytes: number;
}

export async function handleWorkEntryRoutes(
  request: Request,
  url: URL,
  requestId: string,
  deps: WorkEntryRoutesDeps,
): Promise<Response | null> {
  if (url.pathname === "/api/v1/work-entries" && request.method === "GET") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    const entryType = parseOptionalEntryType(url.searchParams.get("entryType"));
    const year = parseOptionalInt(url.searchParams.get("year"), "year");
    const month = parseOptionalInt(url.searchParams.get("month"), "month");
    const limit = parseOptionalInt(url.searchParams.get("limit"), "limit");
    const offset = parseOptionalInt(url.searchParams.get("offset"), "offset");
    const userId = url.searchParams.get("userId") ?? undefined;
    const lotQuery = url.searchParams.get("lot") ?? undefined;

    const result = await deps.listWorkEntriesUseCase.execute(
      { userId: user.id, role: user.role },
      { userId, entryType, year, month, lotQuery, limit, offset },
    );
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  if (url.pathname === "/api/v1/work-entries" && request.method === "PUT") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    const body = await parseJsonBody(request, UpsertWorkEntryBodySchema, deps.maxBodyBytes);
    const result = await deps.upsertWorkEntryUseCase.execute(
      { userId: user.id, role: user.role },
      body,
    );
    return jsonResponse(result, result.created ? 201 : 200, { "X-Request-Id": requestId });
  }

  const deleteMatch = DELETE_ENTRY_PATH_REGEX.exec(url.pathname);
  if (deleteMatch && request.method === "DELETE") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    const entryId = decodePathParam(deleteMatch[1]!);
    await deps.deleteWorkEntryUseCase.execute(
      { userId: user.id, role: user.role },
      entryId,
    );
    return noContentResponse({ "X-Request-Id": requestId });
  }

  return null;
}
