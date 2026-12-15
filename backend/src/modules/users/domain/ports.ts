import type { WorkerSummary } from "./user";

export interface ListWorkersQuery {
  readonly search?: string;
  readonly limit: number;
  readonly offset: number;
}

export interface ListWorkersResult {
  readonly items: WorkerSummary[];
  readonly total: number;
  readonly limit: number;
  readonly offset: number;
  readonly hasMore: boolean;
}

export interface UserRepository {
  createWorker(input: {
    fullName: string;
    username: string;
    passwordHash: string;
  }): Promise<WorkerSummary>;
  listWorkers(query: ListWorkersQuery): Promise<ListWorkersResult>;
  resetWorkerPasswordAndRevokeSessions(input: {
    workerId: string;
    passwordHash: string;
  }): Promise<{ updated: boolean; revokedSessions: number }>;
  upsertSuperadmin(input: {
    fullName: string;
    username: string;
    passwordHash: string;
  }): Promise<{ id: string; username: string; created: boolean }>;
}
