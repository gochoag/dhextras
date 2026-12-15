import type { Clock } from "../../../shared/domain/clock";
import { AppError } from "../../../shared/domain/errors";
import type { TokenService } from "../domain/ports";
import type { AccessTokenClaims, AuthUser, UserRole } from "../domain/types";

const TEXT_ENCODER = new TextEncoder();
const TEXT_DECODER = new TextDecoder();

function toBase64Url(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.length; i += 1) {
    binary += String.fromCharCode(bytes[i] ?? 0);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function fromBase64Url(encoded: string): Uint8Array {
  const padded = encoded.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((encoded.length + 3) % 4);
  const binary = atob(padded);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

export class JwtTokenService implements TokenService {
  private readonly signingKeyPromise: Promise<CryptoKey>;
  public readonly accessTokenTtlSeconds: number;
  public readonly refreshTokenTtlDays: number;
  private readonly clock: Clock;

  constructor(
    jwtSecret: string,
    accessTokenTtlSeconds: number,
    refreshTokenTtlDays: number,
    clock: Clock,
  ) {
    this.accessTokenTtlSeconds = accessTokenTtlSeconds;
    this.refreshTokenTtlDays = refreshTokenTtlDays;
    this.clock = clock;
    this.signingKeyPromise = crypto.subtle.importKey(
      "raw",
      TEXT_ENCODER.encode(jwtSecret),
      { name: "HMAC", hash: "SHA-256" },
      false,
      ["sign", "verify"],
    );
  }

  async signAccessToken(user: Pick<AuthUser, "id" | "username" | "role">): Promise<string> {
    const nowSeconds = Math.floor(this.clock.now().getTime() / 1000);
    const header = toBase64Url(TEXT_ENCODER.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
    const payloadObj: AccessTokenClaims = {
      sub: user.id,
      username: user.username,
      role: user.role,
      iat: nowSeconds,
      exp: nowSeconds + this.accessTokenTtlSeconds,
      jti: crypto.randomUUID(),
    };
    const payload = toBase64Url(TEXT_ENCODER.encode(JSON.stringify(payloadObj)));
    const signingInput = `${header}.${payload}`;
    const key = await this.signingKeyPromise;
    const signatureBuffer = await crypto.subtle.sign(
      "HMAC",
      key,
      TEXT_ENCODER.encode(signingInput),
    );
    const signature = toBase64Url(new Uint8Array(signatureBuffer));
    return `${signingInput}.${signature}`;
  }

  async verifyAccessToken(token: string): Promise<AccessTokenClaims> {
    const parts = token.split(".");
    if (parts.length !== 3) {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token format");
    }

    const [headerPart, payloadPart, signaturePart] = parts;
    if (!headerPart || !payloadPart || !signaturePart) {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token segments");
    }

    let parsedHeader: unknown;
    try {
      parsedHeader = JSON.parse(TEXT_DECODER.decode(fromBase64Url(headerPart)));
    } catch {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token header");
    }

    if (
      typeof parsedHeader !== "object" ||
      parsedHeader === null ||
      Array.isArray(parsedHeader) ||
      (parsedHeader as { alg?: unknown }).alg !== "HS256"
    ) {
      throw new AppError("UNAUTHORIZED", 401, "Unsupported or malformed JWT header");
    }

    let signatureBytes: Uint8Array;
    try {
      signatureBytes = fromBase64Url(signaturePart);
    } catch {
      throw new AppError("UNAUTHORIZED", 401, "Malformed token signature");
    }

    const key = await this.signingKeyPromise;
    const isValidSignature = await crypto.subtle.verify(
      "HMAC",
      key,
      signatureBytes as unknown as BufferSource,
      TEXT_ENCODER.encode(`${headerPart}.${payloadPart}`),
    );
    if (!isValidSignature) {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token signature");
    }

    let parsedClaims: unknown;
    try {
      parsedClaims = JSON.parse(TEXT_DECODER.decode(fromBase64Url(payloadPart)));
    } catch {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token payload");
    }

    if (typeof parsedClaims !== "object" || parsedClaims === null || Array.isArray(parsedClaims)) {
      throw new AppError("UNAUTHORIZED", 401, "Invalid access token payload");
    }
    const claims = parsedClaims as Partial<AccessTokenClaims>;

    const role = claims.role as UserRole | undefined;
    if (
      typeof claims.sub !== "string" ||
      typeof claims.username !== "string" ||
      (role !== "worker" && role !== "superadmin") ||
      typeof claims.exp !== "number" ||
      typeof claims.iat !== "number" ||
      typeof claims.jti !== "string"
    ) {
      throw new AppError("UNAUTHORIZED", 401, "Incomplete access token claims");
    }

    const nowSeconds = Math.floor(this.clock.now().getTime() / 1000);
    if (claims.exp <= nowSeconds) {
      throw new AppError("UNAUTHORIZED", 401, "Access token expired");
    }

    return {
      sub: claims.sub,
      username: claims.username,
      role,
      iat: claims.iat,
      exp: claims.exp,
      jti: claims.jti,
    };
  }

  async generateRefreshToken(): Promise<{ rawToken: string; tokenHash: string }> {
    const randomBytes = new Uint8Array(32);
    crypto.getRandomValues(randomBytes);
    const rawToken = toBase64Url(randomBytes);
    const tokenHash = await this.hashRefreshToken(rawToken);
    return { rawToken, tokenHash };
  }

  async hashRefreshToken(rawToken: string): Promise<string> {
    const digest = await crypto.subtle.digest("SHA-256", TEXT_ENCODER.encode(rawToken));
    return bytesToHex(new Uint8Array(digest));
  }
}
