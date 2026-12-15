import { AppError } from "../../../shared/domain/errors";
import type { Database } from "../../../shared/infrastructure/db/pool";
import type { UserRole } from "../../auth/domain/types";
import type { ListWorkersQuery, ListWorkersResult, UserRepository } from "../domain/ports";
import type { WorkerSummary } from "../domain/user";

interface WorkerRow {
  id: string;
  full_name: string;
  username: string;
  role: UserRole;
  is_active: boolean;
  hours_entry_count: string;
  days_entry_count: string;
  created_at: Date;
}

function isPgUniqueViolation(error: unknown): boolean {
  return (
    typeof error === "object" &&
    error !== null &&
    "code" in error &&
    (error as { code?: string }).code === "23505"
  );
}

function isPgInvalidUuid(error: unknown): boolean {
  return (
    typeof error === "object" &&
    error !== null &&
    "code" in error &&
    (error as { code?: string }).code === "22P02"
  );
}

function mapWorkerSummary(row: WorkerRow): WorkerSummary {
  return {
    id: row.id,
    fullName: row.full_name,
    username: row.username,
    role: row.role,
    isActive: row.is_active,
    hoursEntryCount: Number.parseInt(row.hours_entry_count, 10) || 0,
    daysEntryCount: Number.parseInt(row.days_entry_count, 10) || 0,
    createdAt: new Date(row.created_at).toISOString(),
  };
}

export class PgUserRepository implements UserRepository {
  constructor(private readonly db: Database) {}

  async createWorker(input: {
    fullName: string;
    username: string;
    passwordHash: string;
  }): Promise<WorkerSummary> {
    try {
      const result = await this.db.query<WorkerRow>(
        `INSERT INTO users (full_name, username, password_hash, role, is_active)
         VALUES ($1, $2, $3, 'worker', TRUE)
         RETURNING id, full_name, username, role, is_active, '0'::text AS hours_entry_count, '0'::text AS days_entry_count, created_at`,
        [input.fullName, input.username, input.passwordHash],
      );
      const row = result.rows[0];
      if (!row) {
        throw new Error("Failed to create worker");
      }
      return mapWorkerSummary(row);
    } catch (error) {
      if (isPgUniqueViolation(error)) {
        throw new AppError("DUPLICATE_USERNAME", 409, "Username already exists");
      }
      throw error;
    }
  }

  async listWorkers(query: ListWorkersQuery): Promise<ListWorkersResult> {
    const params: unknown[] = [];
    let whereClause = "WHERE u.role = 'worker'";

    if (query.search) {
      const escapedSearch = query.search.replace(/[\\%_]/g, "\\$&");
      params.push(`%${escapedSearch}%`);
      whereClause += ` AND (u.full_name ILIKE $${params.length} ESCAPE '\\' OR u.username ILIKE $${params.length} ESCAPE '\\')`;
    }

    const countResult = await this.db.query<{ total: string }>(
      `SELECT COUNT(*)::text AS total FROM users u ${whereClause}`,
      params,
    );
    const total = Number.parseInt(countResult.rows[0]?.total ?? "0", 10);

    params.push(query.limit, query.offset);
    const limitParam = `$${params.length - 1}`;
    const offsetParam = `$${params.length}`;

    const rowsResult = await this.db.query<WorkerRow>(
      `SELECT
         u.id,
         u.full_name,
         u.username,
         u.role,
         u.is_active,
         COUNT(we.id) FILTER (WHERE we.entry_type = 'hours')::text AS hours_entry_count,
         COUNT(we.id) FILTER (WHERE we.entry_type = 'days')::text AS days_entry_count,
         u.created_at
       FROM users u
       LEFT JOIN work_entries we ON we.user_id = u.id
       ${whereClause}
       GROUP BY u.id
       ORDER BY u.full_name ASC, u.username ASC
       LIMIT ${limitParam} OFFSET ${offsetParam}`,
      params,
    );

    const items = rowsResult.rows.map(mapWorkerSummary);
    return {
      items,
      total,
      limit: query.limit,
      offset: query.offset,
      hasMore: query.offset + items.length < total,
    };
  }

  async resetWorkerPasswordAndRevokeSessions(input: {
    workerId: string;
    passwordHash: string;
  }): Promise<{ updated: boolean; revokedSessions: number }> {
    try {
      return await this.db.withTransaction(async (tx) => {
        const updateRes = await tx.query(
          `UPDATE users
           SET password_hash = $2, updated_at = NOW()
           WHERE id = $1 AND role = 'worker'`,
          [input.workerId, input.passwordHash],
        );
        if ((updateRes.rowCount ?? 0) === 0) {
          return { updated: false, revokedSessions: 0 };
        }
        const revokeRes = await tx.query(
          `UPDATE refresh_tokens
           SET revoked_at = NOW()
           WHERE user_id = $1 AND revoked_at IS NULL`,
          [input.workerId],
        );
        return {
          updated: true,
          revokedSessions: revokeRes.rowCount ?? 0,
        };
      });
    } catch (error) {
      if (isPgInvalidUuid(error)) {
        return { updated: false, revokedSessions: 0 };
      }
      throw error;
    }
  }

  async upsertSuperadmin(input: {
    fullName: string;
    username: string;
    passwordHash: string;
  }): Promise<{ id: string; username: string; created: boolean }> {
    return this.db.withTransaction(async (tx) => {
      const existing = await tx.query<{ id: string; role: UserRole }>(
        `SELECT id, role FROM users WHERE username = $1 FOR UPDATE`,
        [input.username],
      );
      const found = existing.rows[0];
      if (found) {
        if (found.role !== "superadmin") {
          throw new AppError(
            "DUPLICATE_USERNAME",
            409,
            "Username already belongs to a non-superadmin account",
          );
        }
        await tx.query(
          `UPDATE users
           SET full_name = $2, password_hash = $3, is_active = TRUE, updated_at = NOW()
           WHERE id = $1`,
          [found.id, input.fullName, input.passwordHash],
        );
        await tx.query(
          `UPDATE refresh_tokens
           SET revoked_at = NOW()
           WHERE user_id = $1 AND revoked_at IS NULL`,
          [found.id],
        );
        return { id: found.id, username: input.username, created: false };
      }

      const created = await tx.query<{ id: string }>(
        `INSERT INTO users (full_name, username, password_hash, role, is_active)
         VALUES ($1, $2, $3, 'superadmin', TRUE)
         RETURNING id`,
        [input.fullName, input.username, input.passwordHash],
      );
      const row = created.rows[0];
      if (!row) {
        throw new Error("Failed to insert superadmin account");
      }
      return { id: row.id, username: input.username, created: true };
    });
  }
}
