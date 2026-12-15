export interface RateLimitResult {
  readonly allowed: boolean;
  readonly remaining: number;
  readonly retryAfterSeconds: number;
}

export interface RateLimiter {
  consume(key: string, maxRequests: number, windowMs: number): RateLimitResult;
  reset(key: string): void;
}

interface Bucket {
  timestamps: number[];
  windowMs: number;
}

export class BoundedMemoryRateLimiter implements RateLimiter {
  private readonly buckets = new Map<string, Bucket>();
  private readonly maxBuckets: number;
  private readonly nowProvider: () => number;

  constructor(maxBuckets = 10_000, nowProvider: () => number = () => Date.now()) {
    this.maxBuckets = maxBuckets;
    this.nowProvider = nowProvider;
  }

  consume(key: string, maxRequests: number, windowMs: number): RateLimitResult {
    const now = this.nowProvider();
    const cutoff = now - windowMs;

    let bucket = this.buckets.get(key);
    if (bucket) {
      bucket.timestamps = bucket.timestamps.filter((t) => t > cutoff);
      bucket.windowMs = windowMs;
      // Refresh insertion order for bounded eviction.
      this.buckets.delete(key);
      this.buckets.set(key, bucket);
    } else {
      this.evictIfFull(now);
      bucket = { timestamps: [], windowMs };
      this.buckets.set(key, bucket);
    }

    if (bucket.timestamps.length >= maxRequests) {
      const oldest = bucket.timestamps[0] ?? now;
      const retryMs = Math.max(1_000, oldest + windowMs - now);
      return {
        allowed: false,
        remaining: 0,
        retryAfterSeconds: Math.ceil(retryMs / 1000),
      };
    }

    bucket.timestamps.push(now);
    return {
      allowed: true,
      remaining: Math.max(0, maxRequests - bucket.timestamps.length),
      retryAfterSeconds: 0,
    };
  }

  reset(key: string): void {
    this.buckets.delete(key);
  }

  size(): number {
    return this.buckets.size;
  }

  private evictIfFull(now: number): void {
    if (this.buckets.size < this.maxBuckets) return;
    // First remove expired buckets.
    for (const [bucketKey, bucket] of this.buckets.entries()) {
      const cutoff = now - bucket.windowMs;
      const latest = bucket.timestamps[bucket.timestamps.length - 1] ?? 0;
      if (latest <= cutoff) {
        this.buckets.delete(bucketKey);
      }
    }
    // If still at capacity, evict the least-recently-used entries (oldest Map insertion order).
    while (this.buckets.size >= this.maxBuckets) {
      const oldestKey = this.buckets.keys().next().value;
      if (oldestKey === undefined) break;
      this.buckets.delete(oldestKey);
    }
  }
}
