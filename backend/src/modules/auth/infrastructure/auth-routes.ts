import { z } from "zod";
import {
  extractClientIp,
  parseJsonBody,
  requireAuthenticatedUser,
} from "../../../shared/infrastructure/http/middleware";
import { jsonResponse } from "../../../shared/infrastructure/http/response";
import type { GetCurrentUserUseCase } from "../application/get-me";
import type { LoginUseCase } from "../application/login";
import type { LogoutUseCase } from "../application/logout";
import type { RefreshSessionUseCase } from "../application/refresh";
import type { AuthRepository, TokenService } from "../domain/ports";

const LoginBodySchema = z
  .object({
    username: z.string().min(1).max(60),
    password: z.string().min(1).max(128),
    deviceLabel: z.string().max(100).optional(),
  })
  .strict();

const RefreshBodySchema = z
  .object({
    refreshToken: z.string().min(10).max(512),
    deviceLabel: z.string().max(100).optional(),
  })
  .strict();

const LogoutBodySchema = z
  .object({
    refreshToken: z.string().min(10).max(512).optional(),
    allDevices: z.boolean().optional(),
  })
  .strict();

export interface AuthRoutesDeps {
  readonly loginUseCase: LoginUseCase;
  readonly refreshUseCase: RefreshSessionUseCase;
  readonly logoutUseCase: LogoutUseCase;
  readonly getMeUseCase: GetCurrentUserUseCase;
  readonly authRepo: AuthRepository;
  readonly tokenService: TokenService;
  readonly trustProxy: boolean;
  readonly maxBodyBytes: number;
}

export async function handleAuthRoutes(
  request: Request,
  pathname: string,
  requestId: string,
  socketIp: string | null,
  deps: AuthRoutesDeps,
): Promise<Response | null> {
  if (pathname === "/api/v1/auth/login" && request.method === "POST") {
    const body = await parseJsonBody(request, LoginBodySchema, deps.maxBodyBytes);
    const clientIp = extractClientIp(request, deps.trustProxy, socketIp);
    const result = await deps.loginUseCase.execute({
      username: body.username,
      password: body.password,
      deviceLabel: body.deviceLabel,
      clientIp,
    });
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  if (pathname === "/api/v1/auth/refresh" && request.method === "POST") {
    const body = await parseJsonBody(request, RefreshBodySchema, deps.maxBodyBytes);
    const clientIp = extractClientIp(request, deps.trustProxy, socketIp);
    const result = await deps.refreshUseCase.execute({
      refreshToken: body.refreshToken,
      deviceLabel: body.deviceLabel,
      clientIp,
    });
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  if (pathname === "/api/v1/auth/logout" && request.method === "POST") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    const body = await parseJsonBody(request, LogoutBodySchema, deps.maxBodyBytes);
    const result = await deps.logoutUseCase.execute({
      userId: user.id,
      refreshToken: body.refreshToken,
      allDevices: body.allDevices,
    });
    return jsonResponse(result, 200, { "X-Request-Id": requestId });
  }

  if (pathname === "/api/v1/auth/me" && request.method === "GET") {
    const user = await requireAuthenticatedUser(request, deps.tokenService, deps.authRepo);
    const profile = await deps.getMeUseCase.execute(user.id);
    return jsonResponse({ user: profile }, 200, { "X-Request-Id": requestId });
  }

  return null;
}
