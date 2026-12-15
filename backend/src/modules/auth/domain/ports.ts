import type {
  AccessTokenClaims,
  AuthUser,
  AuthUserWithPasswordHash,
  RefreshTokenRecord,
} from "./types";

export interface CreateRefreshTokenInput {
  readonly userId: string;
  readonly tokenHash: string;
  readonly tokenFamily: string;
  readonly deviceLabel: string | null;
  readonly createdAt: Date;
  readonly expiresAt: Date;
}

export interface RotateRefreshTokenResult {
  readonly status: "rotated" | "not_found" | "reused" | "expired" | "account_disabled";
  readonly user?: AuthUser;
}

export interface AuthRepository {
  findUserByUsername(username: string): Promise<AuthUserWithPasswordHash | null>;
  findUserById(userId: string): Promise<AuthUser | null>;
  createRefreshToken(input: CreateRefreshTokenInput): Promise<RefreshTokenRecord>;
  rotateRefreshToken(params: {
    currentTokenHash: string;
    newTokenHash: string;
    newExpiresAt: Date;
    deviceLabel: string | null;
    now: Date;
  }): Promise<RotateRefreshTokenResult>;
  revokeRefreshTokenByHash(userId: string, tokenHash: string, now: Date): Promise<boolean>;
  revokeAllUserRefreshTokens(userId: string, now: Date): Promise<number>;
}

export interface PasswordHasher {
  hash(plainPassword: string): Promise<string>;
  verify(plainPassword: string, passwordHash: string): Promise<boolean>;
  verifyDummy(plainPassword: string): Promise<void>;
}

export interface TokenService {
  readonly accessTokenTtlSeconds: number;
  readonly refreshTokenTtlDays: number;
  signAccessToken(user: Pick<AuthUser, "id" | "username" | "role">): Promise<string>;
  verifyAccessToken(token: string): Promise<AccessTokenClaims>;
  generateRefreshToken(): Promise<{ rawToken: string; tokenHash: string }>;
  hashRefreshToken(rawToken: string): Promise<string>;
}
