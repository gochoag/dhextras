import type { LogLevel } from "../config";

const LEVEL_WEIGHT: Record<LogLevel, number> = {
  INFO: 1,
  WARN: 2,
  ERROR: 3,
};

const SENSITIVE_KEY_PATTERN = /pass|secret|token|authorization|cookie|hash/i;
const MAX_SANITIZE_DEPTH = 6;

function sanitizeValue(value: unknown, depth: number, seen: WeakSet<object>): unknown {
  if (value === null || value === undefined || typeof value !== "object") {
    return value;
  }
  if (value instanceof Error) {
    return { name: value.name, message: value.message };
  }
  if (value instanceof Date) {
    return value.toISOString();
  }
  if (depth >= MAX_SANITIZE_DEPTH) {
    return "[TRUNCATED]";
  }
  if (seen.has(value)) {
    return "[CIRCULAR]";
  }
  seen.add(value);

  if (Array.isArray(value)) {
    return value.map((item) => sanitizeValue(item, depth + 1, seen));
  }

  const out: Record<string, unknown> = {};
  for (const [key, nested] of Object.entries(value as Record<string, unknown>)) {
    if (SENSITIVE_KEY_PATTERN.test(key)) {
      out[key] = "[REDACTED]";
    } else {
      out[key] = sanitizeValue(nested, depth + 1, seen);
    }
  }
  return out;
}

export function sanitizeLogFields(fields: Record<string, unknown>): Record<string, unknown> {
  return sanitizeValue(fields, 0, new WeakSet<object>()) as Record<string, unknown>;
}

export interface Logger {
  info(event: string, fields?: Record<string, unknown>): void;
  warn(event: string, fields?: Record<string, unknown>): void;
  error(event: string, fields?: Record<string, unknown>): void;
}

export class StdoutLogger implements Logger {
  private readonly minWeight: number;
  private readonly writeLine: (line: string) => void;

  constructor(
    level: LogLevel = "INFO",
    writeLine: (line: string) => void = (line) => {
      process.stdout.write(line);
    },
  ) {
    this.minWeight = LEVEL_WEIGHT[level];
    this.writeLine = writeLine;
  }

  info(event: string, fields: Record<string, unknown> = {}): void {
    this.write("INFO", event, fields);
  }

  warn(event: string, fields: Record<string, unknown> = {}): void {
    this.write("WARN", event, fields);
  }

  error(event: string, fields: Record<string, unknown> = {}): void {
    this.write("ERROR", event, fields);
  }

  private write(level: LogLevel, event: string, fields: Record<string, unknown>): void {
    if (LEVEL_WEIGHT[level] < this.minWeight) return;
    const payload = {
      ts: new Date().toISOString(),
      level,
      event,
      ...sanitizeLogFields(fields),
    };
    this.writeLine(`${JSON.stringify(payload)}\n`);
  }
}

export class SilentLogger implements Logger {
  info(): void {}
  warn(): void {}
  error(): void {}
}
