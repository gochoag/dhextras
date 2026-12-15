import { GetCurrentUserUseCase } from "../../../modules/auth/application/get-me";
import { LoginUseCase } from "../../../modules/auth/application/login";
import { LogoutUseCase } from "../../../modules/auth/application/logout";
import { RefreshSessionUseCase } from "../../../modules/auth/application/refresh";
import type { PasswordHasher, TokenService } from "../../../modules/auth/domain/ports";
import { Argon2PasswordHasher } from "../../../modules/auth/infrastructure/argon2-password-hasher";
import { handleAuthRoutes } from "../../../modules/auth/infrastructure/auth-routes";
import { JwtTokenService } from "../../../modules/auth/infrastructure/jwt-token-service";
import { PgAuthRepository } from "../../../modules/auth/infrastructure/pg-auth-repository";
import {
  CreateWorkerUseCase,
  ListWorkersUseCase,
  ResetWorkerPasswordUseCase,
} from "../../../modules/users/application/worker-use-cases";
import { PgUserRepository } from "../../../modules/users/infrastructure/pg-user-repository";
import { handleUserRoutes } from "../../../modules/users/infrastructure/user-routes";
import {
  DeleteWorkEntryUseCase,
  ListWorkEntriesUseCase,
  UpsertWorkEntryUseCase,
} from "../../../modules/work-entries/application/work-entry-use-cases";
import { PgWorkEntryRepository } from "../../../modules/work-entries/infrastructure/pg-work-entry-repository";
import { handleWorkEntryRoutes } from "../../../modules/work-entries/infrastructure/work-entry-routes";
import type { AppConfig } from "../../config";
import { TimezoneClock, type Clock } from "../../domain/clock";
import { LazyPgDatabase, type Database } from "../db/pool";
import { StdoutLogger, type Logger } from "../logger";
import { BoundedMemoryRateLimiter, type RateLimiter } from "../rate-limiter";
import { errorToResponse, jsonResponse, notFoundRouteResponse } from "./response";

export interface AppInstance {
  fetch(request: Request, socketIp?: string | null): Promise<Response>;
  close(): Promise<void>;
  readonly db: Database;
}

export interface CreateAppOverrides {
  readonly db?: Database;
  readonly clock?: Clock;
  readonly logger?: Logger;
  readonly rateLimiter?: RateLimiter;
  readonly passwordHasher?: PasswordHasher;
  readonly tokenService?: TokenService;
}

export function createApp(config: AppConfig, overrides: CreateAppOverrides = {}): AppInstance {
  const logger = overrides.logger ?? new StdoutLogger(config.logLevel);
  const clock = overrides.clock ?? new TimezoneClock(config.appTimezone);
  const db =
    overrides.db ?? new LazyPgDatabase(config.databaseUrl, config.pgPoolMax, logger);
  const rateLimiter = overrides.rateLimiter ?? new BoundedMemoryRateLimiter(10_000, () => clock.now().getTime());
  const passwordHasher = overrides.passwordHasher ?? new Argon2PasswordHasher();
  const tokenService =
    overrides.tokenService ??
    new JwtTokenService(
      config.jwtSecret,
      config.accessTokenTtlSeconds,
      config.refreshTokenTtlDays,
      clock,
    );

  // Repositories
  const authRepo = new PgAuthRepository(db);
  const userRepo = new PgUserRepository(db);
  const workEntryRepo = new PgWorkEntryRepository(db);

  // Use cases
  const loginUseCase = new LoginUseCase(authRepo, passwordHasher, tokenService, rateLimiter, clock);
  const refreshUseCase = new RefreshSessionUseCase(authRepo, tokenService, rateLimiter, clock);
  const logoutUseCase = new LogoutUseCase(authRepo, tokenService, clock);
  const getMeUseCase = new GetCurrentUserUseCase(authRepo);

  const createWorkerUseCase = new CreateWorkerUseCase(userRepo, passwordHasher);
  const listWorkersUseCase = new ListWorkersUseCase(userRepo);
  const resetWorkerPasswordUseCase = new ResetWorkerPasswordUseCase(userRepo, passwordHasher);

  const listWorkEntriesUseCase = new ListWorkEntriesUseCase(workEntryRepo, clock);
  const upsertWorkEntryUseCase = new UpsertWorkEntryUseCase(workEntryRepo, clock);
  const deleteWorkEntryUseCase = new DeleteWorkEntryUseCase(workEntryRepo, clock);

  async function handleRequest(request: Request, socketIp: string | null = null): Promise<Response> {
    const startedAt = performance.now();
    const url = new URL(request.url);

    // Health endpoint: zero DB queries, zero auth, sub-100ms, works in CI smoke mode without DB.
    if (url.pathname === "/health" && request.method === "GET") {
      return jsonResponse({ status: "ok" }, 200);
    }

    const requestId = crypto.randomUUID();
    let response: Response;

    try {
      response =
        (await handleAuthRoutes(request, url.pathname, requestId, socketIp, {
          loginUseCase,
          refreshUseCase,
          logoutUseCase,
          getMeUseCase,
          authRepo,
          tokenService,
          trustProxy: config.trustProxy,
          maxBodyBytes: config.maxBodyBytes,
        })) ??
        (await handleUserRoutes(request, url, requestId, {
          createWorkerUseCase,
          listWorkersUseCase,
          resetWorkerPasswordUseCase,
          authRepo,
          tokenService,
          maxBodyBytes: config.maxBodyBytes,
        })) ??
        (await handleWorkEntryRoutes(request, url, requestId, {
          listWorkEntriesUseCase,
          upsertWorkEntryUseCase,
          deleteWorkEntryUseCase,
          authRepo,
          tokenService,
          maxBodyBytes: config.maxBodyBytes,
        })) ??
        notFoundRouteResponse(requestId);
    } catch (error) {
      response = errorToResponse(error, requestId, logger);
    }

    const durationMs = Math.round((performance.now() - startedAt) * 100) / 100;
    logger.info("http_request", {
      requestId,
      method: request.method,
      path: url.pathname,
      status: response.status,
      durationMs,
    });
    return response;
  }

  return {
    fetch: handleRequest,
    close: async () => {
      await db.close();
    },
    db,
  };
}
