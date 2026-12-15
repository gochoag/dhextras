import type { Clock } from "../../../shared/domain/clock";
import { AppError } from "../../../shared/domain/errors";
import type { UserRole } from "../../auth/domain/types";
import { parseLotList } from "../domain/lot-code";
import type { ListWorkEntriesResult, WorkEntryRepository } from "../domain/ports";
import {
  assertMonthFilterAllowed,
  assertWorkDateMutable,
  getMonthDateBounds,
  parseIsoWorkDate,
} from "../domain/work-date";
import type { EntryType, WorkEntry } from "../domain/work-entry";

export interface ActorContext {
  readonly userId: string;
  readonly role: UserRole;
}

export class ListWorkEntriesUseCase {
  constructor(
    private readonly repo: WorkEntryRepository,
    private readonly clock: Clock,
  ) {}

  async execute(
    actor: ActorContext,
    input: {
      userId?: string;
      entryType?: EntryType;
      year?: number;
      month?: number;
      lotQuery?: string;
      limit?: number;
      offset?: number;
    },
  ): Promise<ListWorkEntriesResult> {
    const limit = Math.min(Math.max(input.limit ?? 50, 1), 100);
    const offset = Math.max(input.offset ?? 0, 0);

    let startDateIso: string | undefined;
    let endExclusiveDateIso: string | undefined;
    if (input.year !== undefined || input.month !== undefined) {
      if (input.year === undefined || input.month === undefined) {
        throw new AppError("VALIDATION_ERROR", 400, "Both year and month must be provided together");
      }
      assertMonthFilterAllowed(input.year, input.month, this.clock);
      const bounds = getMonthDateBounds(input.year, input.month);
      startDateIso = bounds.startIso;
      endExclusiveDateIso = bounds.endExclusiveIso;
    }

    // Strict IDOR protection: workers can never query another user's entries.
    const scopedUserId = actor.role === "superadmin" ? input.userId?.trim() || undefined : actor.userId;
    const lotQuery = input.lotQuery?.trim().toUpperCase() || undefined;

    return this.repo.list({
      userId: scopedUserId,
      entryType: input.entryType,
      startDateIso,
      endExclusiveDateIso,
      lotQuery,
      limit,
      offset,
    });
  }
}

export class UpsertWorkEntryUseCase {
  constructor(
    private readonly repo: WorkEntryRepository,
    private readonly clock: Clock,
  ) {}

  async execute(
    actor: ActorContext,
    input: {
      targetUserId?: string;
      entryType: EntryType;
      workDate: string;
      lots: readonly string[];
    },
  ): Promise<{ entry: WorkEntry; created: boolean }> {
    const { iso: normalizedDate } = parseIsoWorkDate(input.workDate);
    assertWorkDateMutable(normalizedDate, actor.role, this.clock);
    const normalizedLots = parseLotList(input.lots);

    let ownerUserId: string;
    if (actor.role === "superadmin") {
      const requested = input.targetUserId?.trim();
      if (!requested) {
        throw new AppError("VALIDATION_ERROR", 400, "Superadmin must specify targetUserId");
      }
      const exists = await this.repo.workerExists(requested);
      if (!exists) {
        throw new AppError("NOT_FOUND", 404, "Target worker account not found");
      }
      ownerUserId = requested;
    } else {
      // Workers always write strictly to their own userId, ignoring any client-supplied targetUserId.
      ownerUserId = actor.userId;
    }

    return this.repo.upsert({
      userId: ownerUserId,
      entryType: input.entryType,
      workDate: normalizedDate,
      lots: normalizedLots,
      actorUserId: actor.userId,
    });
  }
}

export class DeleteWorkEntryUseCase {
  constructor(
    private readonly repo: WorkEntryRepository,
    private readonly clock: Clock,
  ) {}

  async execute(actor: ActorContext, entryId: string): Promise<void> {
    const existing = await this.repo.findById(entryId);
    if (!existing) {
      throw new AppError("NOT_FOUND", 404, "Work entry not found");
    }

    if (actor.role !== "superadmin") {
      // Do not reveal existence of another user's entry ID.
      if (existing.userId !== actor.userId) {
        throw new AppError("NOT_FOUND", 404, "Work entry not found");
      }
      assertWorkDateMutable(existing.workDate, "worker", this.clock);
    }

    await this.repo.deleteById(existing.id);
  }
}
