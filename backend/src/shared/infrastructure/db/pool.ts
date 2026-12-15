import { Pool, type PoolClient, type QueryResult, type QueryResultRow } from "pg";
import { AppError } from "../../domain/errors";
import type { Logger } from "../logger";

export interface DatabaseClient {
  query<T extends QueryResultRow = QueryResultRow>(
    sql: string,
    params?: readonly unknown[],
  ): Promise<QueryResult<T>>;
}

export interface Database extends DatabaseClient {
  withTransaction<T>(fn: (client: DatabaseClient) => Promise<T>): Promise<T>;
  close(): Promise<void>;
}

export class LazyPgDatabase implements Database {
  private pool: Pool | null = null;
  private readonly databaseUrl: string | null;
  private readonly maxConnections: number;
  private readonly logger: Logger;

  constructor(databaseUrl: string | null, maxConnections: number, logger: Logger) {
    this.databaseUrl = databaseUrl;
    this.maxConnections = maxConnections;
    this.logger = logger;
  }

  private getPool(): Pool {
    if (!this.databaseUrl) {
      throw new AppError("SERVICE_UNAVAILABLE", 503, "Database connection is not configured");
    }
    if (!this.pool) {
      this.pool = new Pool({
        connectionString: this.databaseUrl,
        max: this.maxConnections,
        idleTimeoutMillis: 30_000,
        connectionTimeoutMillis: 5_000,
        statement_timeout: 30_000,
        idle_in_transaction_session_timeout: 60_000,
      });
      this.pool.on("error", (err) => {
        this.logger.error("pg_pool_error", { error: err });
      });
    }
    return this.pool;
  }

  async query<T extends QueryResultRow = QueryResultRow>(
    sql: string,
    params: readonly unknown[] = [],
  ): Promise<QueryResult<T>> {
    return this.getPool().query<T>(sql, params as unknown[]);
  }

  async withTransaction<T>(fn: (client: DatabaseClient) => Promise<T>): Promise<T> {
    const client: PoolClient = await this.getPool().connect();
    try {
      await client.query("BEGIN");
      const wrapped: DatabaseClient = {
        query: <R extends QueryResultRow = QueryResultRow>(
          sql: string,
          params: readonly unknown[] = [],
        ) => client.query<R>(sql, params as unknown[]),
      };
      const result = await fn(wrapped);
      await client.query("COMMIT");
      return result;
    } catch (error) {
      try {
        await client.query("ROLLBACK");
      } catch (rollbackError) {
        this.logger.error("pg_rollback_failed", { error: rollbackError });
      }
      throw error;
    } finally {
      client.release();
    }
  }

  async close(): Promise<void> {
    if (!this.pool) return;
    const activePool = this.pool;
    this.pool = null;
    await activePool.end();
  }
}
