import { AppError } from "../../../shared/domain/errors";
import type { AuthRepository } from "../domain/ports";

export class GetCurrentUserUseCase {
  constructor(private readonly authRepo: AuthRepository) {}

  async execute(userId: string) {
    const user = await this.authRepo.findUserById(userId);
    if (!user) {
      throw new AppError("UNAUTHORIZED", 401, "Authenticated user not found");
    }
    if (!user.isActive) {
      throw new AppError("ACCOUNT_DISABLED", 403, "User account is disabled");
    }
    return {
      id: user.id,
      fullName: user.fullName,
      username: user.username,
      role: user.role,
    };
  }
}
