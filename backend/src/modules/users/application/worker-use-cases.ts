import { AppError } from "../../../shared/domain/errors";
import type { PasswordHasher } from "../../auth/domain/ports";
import type { UserRepository } from "../domain/ports";
import {
  normalizeFullName,
  normalizeUsername,
  validatePassword,
  type WorkerSummary,
} from "../domain/user";

export class CreateWorkerUseCase {
  constructor(
    private readonly userRepo: UserRepository,
    private readonly passwordHasher: PasswordHasher,
  ) {}

  async execute(input: {
    fullName: string;
    username: string;
    password: string;
  }): Promise<WorkerSummary> {
    const fullName = normalizeFullName(input.fullName);
    const username = normalizeUsername(input.username);
    const password = validatePassword(input.password);
    const passwordHash = await this.passwordHasher.hash(password);

    return this.userRepo.createWorker({ fullName, username, passwordHash });
  }
}

export class ListWorkersUseCase {
  constructor(private readonly userRepo: UserRepository) {}

  async execute(input: { search?: string; limit?: number; offset?: number }) {
    const limit = Math.min(Math.max(input.limit ?? 50, 1), 100);
    const offset = Math.max(input.offset ?? 0, 0);
    const search = input.search?.trim() || undefined;
    return this.userRepo.listWorkers({ search, limit, offset });
  }
}

export class ResetWorkerPasswordUseCase {
  constructor(
    private readonly userRepo: UserRepository,
    private readonly passwordHasher: PasswordHasher,
  ) {}

  async execute(input: { workerId: string; newPassword: string }) {
    const password = validatePassword(input.newPassword);
    const passwordHash = await this.passwordHasher.hash(password);
    const result = await this.userRepo.resetWorkerPasswordAndRevokeSessions({
      workerId: input.workerId,
      passwordHash,
    });
    if (!result.updated) {
      throw new AppError("NOT_FOUND", 404, "Worker account not found");
    }
    return result;
  }
}
