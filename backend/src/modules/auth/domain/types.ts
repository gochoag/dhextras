export type UserRole = "worker" | "superadmin";

export interface AuthUser {
  readonly id: string;
  readonly fullName: string;
  readonly username: string;
  readonly role: UserRole;
  readonly isActive: boolean;
}

export interface AuthUserWithPasswordHash extends AuthUser {
  readonly passwordHash: string;
}

export interface RefreshTokenRecord {
  readonly id: string;
  readonly userId: string;
  readonly tokenHash: string;
  readonly tokenFamily: string;
  readonly deviceLabel: string | null;
  readonly expiresAt: Date;
  readonly revokedAt: Date | null;
  readonly replacedById: string | null;
}

export interface AccessTokenClaims {
  readonly sub: string;
  readonly username: string;
  readonly role: UserRole;
  readonly iat: number;
  readonly exp: number;
  readonly jti: string;
}

export interface AuthSessionResult {
  readonly accessToken: string;
  readonly refreshToken: string;
  readonly expiresIn: number;
  readonly user: {
    readonly id: string;
    readonly fullName: string;
    readonly username: string;
    readonly role: UserRole;
  };
}
