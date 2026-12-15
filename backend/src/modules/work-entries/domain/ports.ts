import type { EntryType, WorkEntry } from "./work-entry";

export interface ListWorkEntriesFilter {
  readonly userId?: string;
  readonly entryType?: EntryType;
  readonly startDateIso?: string;
  readonly endExclusiveDateIso?: string;
  readonly lotQuery?: string;
  readonly limit: number;
  readonly offset: number;
}

export interface ListWorkEntriesResult {
  readonly items: WorkEntry[];
  readonly total: number;
  readonly limit: number;
  readonly offset: number;
  readonly hasMore: boolean;
}

export interface UpsertWorkEntryRecordInput {
  readonly userId: string;
  readonly entryType: EntryType;
  readonly workDate: string;
  readonly lots: string[];
  readonly actorUserId: string;
}

export interface WorkEntryRepository {
  findById(entryId: string): Promise<WorkEntry | null>;
  list(filter: ListWorkEntriesFilter): Promise<ListWorkEntriesResult>;
  upsert(input: UpsertWorkEntryRecordInput): Promise<{ entry: WorkEntry; created: boolean }>;
  deleteById(entryId: string): Promise<boolean>;
  workerExists(userId: string): Promise<boolean>;
}
