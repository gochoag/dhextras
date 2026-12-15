import type { Clock } from "../../../shared/domain/clock";
import { AppError } from "../../../shared/domain/errors";
import type { RateLimiter } from "../../../shared/infrastructure/rate-limiter";
import type { AuthRepository, TokenService } from "../domain/ports";
import type { AuthSessionResult } from "../domain/types";

const REFRESH_WINDOW_MS = 15 * 60 * 1000;
const MAX_REFRESH_PER_IP = 40;

export interface RefreshSessionInput {
  readonly refreshToken: string;
  readonly clientIp: string;
  readonly deviceLabel?: string | null;
}

export class RefreshSessionUseCase {
  constructor(
    private readonly authRepo: AuthRepository,
    private readonly tokenService: TokenService,
    private readonly rateLimiter: RateLimiter,
    private readonly clock: Clock,
  ) {}

  async execute(input: RefreshSessionInput): Promise<AuthSessionResult> {
    const rawToken = input.refreshToken.trim();
    if (!rawToken) {
      throw new AppError("INVALID_REFRESH_TOKEN", 401, "Refresh token is required");
    }

    const ipLimit = this.rateLimiter.consume(
      `refresh:ip:${input.clientIp}`,
      MAX_REFRESH_PER_IP,
      REFRESH_WINDOW_MS,
    );
    if (!ipLimit.allowed) {
      throw new AppError("RATE_LIMITED", 429, "Too many refresh attempts", {
        retryAfterSeconds: ipLimit.retryAfterSeconds,
      });
    }

    const currentTokenHash = await this.tokenService.hashRefreshToken(rawToken);
    const nextPair = await this.tokenService.generateRefreshToken();
    const now = this.clock.now();
    const newExpiresAt = new Date(
      now.getTime() + this.tokenService.refreshTokenTtlDays * 24 * 60 * 60 * 1000,
    );

    const rotation = await this.authRepo.rotateRefreshToken({
      currentTokenHash,
      newTokenHash: nextPair.tokenHash,
      newExpiresAt,
      deviceLabel: input.deviceLabel?.trim().slice(0, 100) || null,
      now,
    });

    if (rotation.status === "account_disabled") {
      throw new AppError("ACCOUNT_DISABLED", 403, "User account is disabled");
    }
    if (rotation.status !== "rotated" || !rotation.user) {
      throw new AppError("INVALID_REFRESH_TOKEN", 401, "Refresh token is invalid or expired");
    }

    const accessToken = await this.tokenService.signAccessToken(rotation.user);

    return {
      accessToken,
      refreshToken: nextPair.rawToken,
      expiresIn: this.tokenService.accessTokenTtlSeconds,
      user: {
        id: rotation.user.id,
        fullName: rotation.user.fullName,
        username: rotation.user.username,
        role: rotation.user.role,
      },
    };
  }
}
