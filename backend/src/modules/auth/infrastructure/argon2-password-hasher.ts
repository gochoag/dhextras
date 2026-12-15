import type { PasswordHasher } from "../domain/ports";

export class Argon2PasswordHasher implements PasswordHasher {
  private dummyHashPromise: Promise<string> | null = null;

  async hash(plainPassword: string): Promise<string> {
    return Bun.password.hash(plainPassword, {
      algorithm: "argon2id",
      memoryCost: 19456,
      timeCost: 2,
    });
  }

  async verify(plainPassword: string, passwordHash: string): Promise<boolean> {
    try {
      return await Bun.password.verify(plainPassword, passwordHash);
    } catch {
      return false;
    }
  }

  async verifyDummy(plainPassword: string): Promise<void> {
    if (!this.dummyHashPromise) {
      this.dummyHashPromise = this.hash("dummy-timing-equalization-password");
    }
    const dummyHash = await this.dummyHashPromise;
    await this.verify(plainPassword, dummyHash);
  }
}
