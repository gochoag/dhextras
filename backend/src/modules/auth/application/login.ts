import type { Clock } from "../../../shared/domain/clock";
import { AppError } from "../../../shared/domain/errors";
import type { RateLimiter } from "../../../shared/infrastructure/rate-limiter";
import type { AuthRepository, PasswordHasher, TokenService } from "../domain/ports";
import type { AuthSessionResult } from "../domain/types";

const LOGIN_WINDOW_MS = 15 * 60 * 1000;
const MAX_ATTEMPTS_PER_IP = 20;
const MAX_ATTEMPTS_PER_ACCOUNT = 8;

export interface LoginInput {
  readonly username: string;
  readonly password: string;
  readonly clientIp: string;
  readonly deviceLabel?: string | null;
}

export class LoginUseCase {
  constructor(
    private readonly authRepo: AuthRepository,
    private readonly passwordHasher: PasswordHasher,
    private readonly tokenService: TokenService,
    private readonly rateLimiter: RateLimiter,
    private readonly clock: Clock,
  ) {}

  async execute(input: LoginInput): Promise<AuthSessionResult> {
    const normalizedUsername = input.username.trim().toLowerCase();
    if (!normalizedUsername || !input.password) {
      throw new AppError("VALIDATION_ERROR", 400, "Username and password are required");
    }

    const ipLimit = this.rateLimiter.consume(
      `login:ip:${input.clientIp}`,
      MAX_ATTEMPTS_PER_IP,
      LOGIN_WINDOW_MS,
    );
    if (!ipLimit.allowed) {
      throw new AppError("RATE_LIMITED", 429, "Too many login attempts from this network", {
        retryAfterSeconds: ipLimit.retryAfterSeconds,
      });
    }

    const accountKey = `login:acct:${input.clientIp}:${normalizedUsername}`;
    const acctLimit = this.rateLimiter.consume(
      accountKey,
      MAX_ATTEMPTS_PER_ACCOUNT,
      LOGIN_WINDOW_MS,
    );
    if (!acctLimit.allowed) {
      throw new AppError("RATE_LIMITED", 429, "Too many login attempts for this account", {
        retryAfterSeconds: acctLimit.retryAfterSeconds,
      });
    }

    const user = await this.authRepo.findUserByUsername(normalizedUsername);
    if (!user) {
      await this.passwordHasher.verifyDummy(input.password);
      throw new AppError("INVALID_CREDENTIALS", 401, "Invalid username or password");
    }

    const passwordValid = await this.passwordHasher.verify(input.password, user.passwordHash);
    if (!passwordValid) {
      throw new AppError("INVALID_CREDENTIALS", 401, "Invalid username or password");
    }

    if (!user.isActive) {
      throw new AppError("ACCOUNT_DISABLED", 403, "User account is disabled");
    }

    // Successful authentication clears per-account failed attempt pressure.
    this.rateLimiter.reset(accountKey);

    const [accessToken, refreshPair] = await Promise.all([
      this.tokenService.signAccessToken(user),
      this.tokenService.generateRefreshToken(),
    ]);

    const now = this.clock.now();
    const expiresAt = new Date(
      now.getTime() + this.tokenService.refreshTokenTtlDays * 24 * 60 * 60 * 1000,
    );

    await this.authRepo.createRefreshToken({
      userId: user.id,
      tokenHash: refreshPair.tokenHash,
      tokenFamily: crypto.randomUUID(),
      deviceLabel: input.deviceLabel?.trim().slice(0, 100) || null,
      createdAt: now,
      expiresAt,
    });

    return {
      accessToken,
      refreshToken: refreshPair.rawToken,
      expiresIn: this.tokenService.accessTokenTtlSeconds,
      user: {
        id: user.id,
        fullName: user.fullName,
        username: user.username,
        role: user.role,
      },
    };
  }
}
