import type { Database } from "../../../shared/infrastructure/db/pool";
import { formatEntryLiteral } from "../domain/lot-code";
import type {
  ListWorkEntriesFilter,
  ListWorkEntriesResult,
  UpsertWorkEntryRecordInput,
  WorkEntryRepository,
} from "../domain/ports";
import type { EntryType, WorkEntry } from "../domain/work-entry";

interface WorkEntryRow {
  id: string;
  user_id: string;
  worker_full_name: string;
  worker_username: string;
  entry_type: EntryType;
  work_date: string;
  lots: string[];
  created_at: Date;
  updated_at: Date;
  inserted?: boolean;
}

function isPgInvalidUuid(error: unknown): boolean {
  return (
    typeof error === "object" &&
    error !== null &&
    "code" in error &&
    (error as { code?: string }).code === "22P02"
  );
}

function mapWorkEntry(row: WorkEntryRow): WorkEntry {
  return {
    id: row.id,
    userId: row.user_id,
    workerFullName: row.worker_full_name,
    workerUsername: row.worker_username,
    entryType: row.entry_type,
    workDate: row.work_date,
    lots: row.lots,
    literalFormat: formatEntryLiteral(row.work_date, row.lots),
    createdAt: new Date(row.created_at).toISOString(),
    updatedAt: new Date(row.updated_at).toISOString(),
  };
}

export class PgWorkEntryRepository implements WorkEntryRepository {
  constructor(private readonly db: Database) {}

  async findById(entryId: string): Promise<WorkEntry | null> {
    try {
      const result = await this.db.query<WorkEntryRow>(
        `SELECT
           we.id,
           we.user_id,
           u.full_name AS worker_full_name,
           u.username AS worker_username,
           we.entry_type,
           to_char(we.work_date, 'YYYY-MM-DD') AS work_date,
           we.lots,
           we.created_at,
           we.updated_at
         FROM work_entries we
         INNER JOIN users u ON u.id = we.user_id
         WHERE we.id = $1
         LIMIT 1`,
        [entryId],
      );
      const row = result.rows[0];
      return row ? mapWorkEntry(row) : null;
    } catch (error) {
      if (isPgInvalidUuid(error)) return null;
      throw error;
    }
  }

  async list(filter: ListWorkEntriesFilter): Promise<ListWorkEntriesResult> {
    const conditions: string[] = [];
    const params: unknown[] = [];

    if (filter.userId) {
      params.push(filter.userId);
      conditions.push(`we.user_id = $${params.length}`);
    }
    if (filter.entryType) {
      params.push(filter.entryType);
      conditions.push(`we.entry_type = $${params.length}`);
    }
    if (filter.startDateIso && filter.endExclusiveDateIso) {
      params.push(filter.startDateIso);
      conditions.push(`we.work_date >= $${params.length}::date`);
      params.push(filter.endExclusiveDateIso);
      conditions.push(`we.work_date < $${params.length}::date`);
    }
    if (filter.lotQuery) {
      const escapedLot = filter.lotQuery.replace(/[\\%_]/g, "\\$&");
      params.push(`%${escapedLot}%`);
      conditions.push(
        `EXISTS (SELECT 1 FROM unnest(we.lots) AS lot_code WHERE lot_code LIKE $${params.length} ESCAPE '\\')`,
      );
    }

    const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(" AND ")}` : "";

    try {
      const countResult = await this.db.query<{ total: string }>(
        `SELECT COUNT(*)::text AS total FROM work_entries we ${whereClause}`,
        params,
      );
      const total = Number.parseInt(countResult.rows[0]?.total ?? "0", 10);

      params.push(filter.limit, filter.offset);
      const limitParam = `$${params.length - 1}`;
      const offsetParam = `$${params.length}`;

      const rowsResult = await this.db.query<WorkEntryRow>(
        `SELECT
           we.id,
           we.user_id,
           u.full_name AS worker_full_name,
           u.username AS worker_username,
           we.entry_type,
           to_char(we.work_date, 'YYYY-MM-DD') AS work_date,
           we.lots,
           we.created_at,
           we.updated_at
         FROM work_entries we
         INNER JOIN users u ON u.id = we.user_id
         ${whereClause}
         ORDER BY we.work_date DESC, u.full_name ASC, we.entry_type ASC
         LIMIT ${limitParam} OFFSET ${offsetParam}`,
        params,
      );

      const items = rowsResult.rows.map(mapWorkEntry);
      return {
        items,
        total,
        limit: filter.limit,
        offset: filter.offset,
        hasMore: filter.offset + items.length < total,
      };
    } catch (error) {
      if (isPgInvalidUuid(error)) {
        return {
          items: [],
          total: 0,
          limit: filter.limit,
          offset: filter.offset,
          hasMore: false,
        };
      }
      throw error;
    }
  }

  async upsert(input: UpsertWorkEntryRecordInput): Promise<{ entry: WorkEntry; created: boolean }> {
    const result = await this.db.query<WorkEntryRow>(
      `WITH upserted AS (
         INSERT INTO work_entries (user_id, entry_type, work_date, lots, created_by, updated_by)
         VALUES ($1, $2, $3::date, $4::text[], $5, $5)
         ON CONFLICT (user_id, entry_type, work_date)
         DO UPDATE SET
           lots = EXCLUDED.lots,
           updated_by = EXCLUDED.updated_by,
           updated_at = NOW()
         RETURNING
           id,
           user_id,
           entry_type,
           to_char(work_date, 'YYYY-MM-DD') AS work_date,
           lots,
           created_at,
           updated_at,
           (xmax = 0) AS inserted
       )
       SELECT
         upserted.id,
         upserted.user_id,
         u.full_name AS worker_full_name,
         u.username AS worker_username,
         upserted.entry_type,
         upserted.work_date,
         upserted.lots,
         upserted.created_at,
         upserted.updated_at,
         upserted.inserted
       FROM upserted
       INNER JOIN users u ON u.id = upserted.user_id`,
      [input.userId, input.entryType, input.workDate, input.lots, input.actorUserId],
    );

    const row = result.rows[0];
    if (!row) {
      throw new Error("Failed to upsert work entry");
    }
    return {
      entry: mapWorkEntry(row),
      created: Boolean(row.inserted),
    };
  }

  async deleteById(entryId: string): Promise<boolean> {
    try {
      const result = await this.db.query("DELETE FROM work_entries WHERE id = $1", [entryId]);
      return (result.rowCount ?? 0) > 0;
    } catch (error) {
      if (isPgInvalidUuid(error)) return false;
      throw error;
    }
  }

  async workerExists(userId: string): Promise<boolean> {
    try {
      const result = await this.db.query<{ id: string }>(
        `SELECT id FROM users WHERE id = $1 AND role = 'worker' LIMIT 1`,
        [userId],
      );
      return result.rows.length > 0;
    } catch (error) {
      if (isPgInvalidUuid(error)) return false;
      throw error;
    }
  }
}
