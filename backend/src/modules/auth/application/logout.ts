import type { Clock } from "../../../shared/domain/clock";
import type { AuthRepository, TokenService } from "../domain/ports";

export interface LogoutInput {
  readonly userId: string;
  readonly refreshToken?: string | null;
  readonly allDevices?: boolean;
}

export class LogoutUseCase {
  constructor(
    private readonly authRepo: AuthRepository,
    private readonly tokenService: TokenService,
    private readonly clock: Clock,
  ) {}

  async execute(input: LogoutInput): Promise<{ revokedCount: number }> {
    const now = this.clock.now();
    if (input.allDevices) {
      const revokedCount = await this.authRepo.revokeAllUserRefreshTokens(input.userId, now);
      return { revokedCount };
    }

    const raw = input.refreshToken?.trim();
    if (!raw) {
      return { revokedCount: 0 };
    }

    const tokenHash = await this.tokenService.hashRefreshToken(raw);
    const revoked = await this.authRepo.revokeRefreshTokenByHash(input.userId, tokenHash, now);
    return { revokedCount: revoked ? 1 : 0 };
  }
}
