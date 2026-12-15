import type { Database } from "../../../shared/infrastructure/db/pool";
import type {
  AuthRepository,
  CreateRefreshTokenInput,
  RotateRefreshTokenResult,
} from "../domain/ports";
import type {
  AuthUser,
  AuthUserWithPasswordHash,
  RefreshTokenRecord,
  UserRole,
} from "../domain/types";

interface UserRow {
  id: string;
  full_name: string;
  username: string;
  password_hash: string;
  role: UserRole;
  is_active: boolean;
}

interface RefreshTokenRow {
  id: string;
  user_id: string;
  token_hash: string;
  token_family: string;
  device_label: string | null;
  expires_at: Date;
  revoked_at: Date | null;
  replaced_by_id: string | null;
}

function mapUser(row: Omit<UserRow, "password_hash">): AuthUser {
  return {
    id: row.id,
    fullName: row.full_name,
    username: row.username,
    role: row.role,
    isActive: row.is_active,
  };
}

function mapRefreshToken(row: RefreshTokenRow): RefreshTokenRecord {
  return {
    id: row.id,
    userId: row.user_id,
    tokenHash: row.token_hash,
    tokenFamily: row.token_family,
    deviceLabel: row.device_label,
    expiresAt: new Date(row.expires_at),
    revokedAt: row.revoked_at ? new Date(row.revoked_at) : null,
    replacedById: row.replaced_by_id,
  };
}

export class PgAuthRepository implements AuthRepository {
  constructor(private readonly db: Database) {}

  async findUserByUsername(username: string): Promise<AuthUserWithPasswordHash | null> {
    const result = await this.db.query<UserRow>(
      `SELECT id, full_name, username, password_hash, role, is_active
       FROM users
       WHERE username = $1
       LIMIT 1`,
      [username],
    );
    const row = result.rows[0];
    if (!row) return null;
    return {
      ...mapUser(row),
      passwordHash: row.password_hash,
    };
  }

  async findUserById(userId: string): Promise<AuthUser | null> {
    const result = await this.db.query<Omit<UserRow, "password_hash">>(
      `SELECT id, full_name, username, role, is_active
       FROM users
       WHERE id = $1
       LIMIT 1`,
      [userId],
    );
    const row = result.rows[0];
    return row ? mapUser(row) : null;
  }

  async createRefreshToken(input: CreateRefreshTokenInput): Promise<RefreshTokenRecord> {
    const result = await this.db.query<RefreshTokenRow>(
      `INSERT INTO refresh_tokens (user_id, token_hash, token_family, device_label, created_at, expires_at)
       VALUES ($1, $2, $3, $4, $5, $6)
       RETURNING id, user_id, token_hash, token_family, device_label, expires_at, revoked_at, replaced_by_id`,
      [
        input.userId,
        input.tokenHash,
        input.tokenFamily,
        input.deviceLabel,
        input.createdAt,
        input.expiresAt,
      ],
    );
    const row = result.rows[0];
    if (!row) {
      throw new Error("Failed to persist refresh token");
    }
    return mapRefreshToken(row);
  }

  async rotateRefreshToken(params: {
    currentTokenHash: string;
    newTokenHash: string;
    newExpiresAt: Date;
    deviceLabel: string | null;
    now: Date;
  }): Promise<RotateRefreshTokenResult> {
    return this.db.withTransaction(async (tx) => {
      const existingResult = await tx.query<RefreshTokenRow>(
        `SELECT id, user_id, token_hash, token_family, device_label, expires_at, revoked_at, replaced_by_id
         FROM refresh_tokens
         WHERE token_hash = $1
         FOR UPDATE`,
        [params.currentTokenHash],
      );

      const existing = existingResult.rows[0];
      if (!existing) {
        return { status: "not_found" };
      }

      // Token reuse detected: revoke the entire token family immediately.
      if (existing.revoked_at !== null) {
        await tx.query(
          `UPDATE refresh_tokens
           SET revoked_at = COALESCE(revoked_at, $2)
           WHERE token_family = $1`,
          [existing.token_family, params.now],
        );
        return { status: "reused" };
      }

      if (new Date(existing.expires_at).getTime() <= params.now.getTime()) {
        await tx.query(
          `UPDATE refresh_tokens
           SET revoked_at = $2
           WHERE id = $1`,
          [existing.id, params.now],
        );
        return { status: "expired" };
      }

      const userResult = await tx.query<Omit<UserRow, "password_hash">>(
        `SELECT id, full_name, username, role, is_active
         FROM users
         WHERE id = $1
         LIMIT 1`,
        [existing.user_id],
      );
      const userRow = userResult.rows[0];
      if (!userRow || !userRow.is_active) {
        await tx.query(
          `UPDATE refresh_tokens
           SET revoked_at = COALESCE(revoked_at, $2)
           WHERE token_family = $1`,
          [existing.token_family, params.now],
        );
        return { status: "account_disabled" };
      }

      const insertedResult = await tx.query<{ id: string }>(
        `INSERT INTO refresh_tokens (user_id, token_hash, token_family, device_label, created_at, expires_at)
         VALUES ($1, $2, $3, $4, $5, $6)
         RETURNING id`,
        [
          existing.user_id,
          params.newTokenHash,
          existing.token_family,
          params.deviceLabel ?? existing.device_label,
          params.now,
          params.newExpiresAt,
        ],
      );
      const inserted = insertedResult.rows[0];
      if (!inserted) {
        throw new Error("Failed to insert rotated refresh token");
      }

      await tx.query(
        `UPDATE refresh_tokens
         SET revoked_at = $3, replaced_by_id = $2
         WHERE id = $1`,
        [existing.id, inserted.id, params.now],
      );

      return {
        status: "rotated",
        user: mapUser(userRow),
      };
    });
  }

  async revokeRefreshTokenByHash(userId: string, tokenHash: string, now: Date): Promise<boolean> {
    const result = await this.db.query(
      `UPDATE refresh_tokens
       SET revoked_at = $3
       WHERE user_id = $1 AND token_hash = $2 AND revoked_at IS NULL`,
      [userId, tokenHash, now],
    );
    return (result.rowCount ?? 0) > 0;
  }

  async revokeAllUserRefreshTokens(userId: string, now: Date): Promise<number> {
    const result = await this.db.query(
      `UPDATE refresh_tokens
       SET revoked_at = $2
       WHERE user_id = $1 AND revoked_at IS NULL`,
      [userId, now],
    );
    return result.rowCount ?? 0;
  }
}
