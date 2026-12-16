import { AppError } from "../../../shared/domain/errors";

const LOT_CODE_REGEX = /^[A-Z][1-9][0-9]?$/;
const MAX_LOTS_PER_ENTRY = 30;

export function parseLotCode(raw: string): string {
  const normalized = raw.trim().toUpperCase();
  if (!LOT_CODE_REGEX.test(normalized)) {
    throw new AppError(
      "INVALID_LOT_CODE",
      400,
      `Invalid lot code "${raw}": expected [A-Z] without N-tilde followed by 1 to 99 without leading zero`,
      { invalidLot: raw },
    );
  }
  return normalized;
}

export function parseLotList(rawLots: readonly string[]): string[] {
  if (!Array.isArray(rawLots) || rawLots.length < 1 || rawLots.length > MAX_LOTS_PER_ENTRY) {
    throw new AppError(
      "INVALID_LOT_CODE",
      400,
      `Lots list must contain between 1 and ${MAX_LOTS_PER_ENTRY} valid lot codes`,
    );
  }

  const normalized: string[] = [];
  const seen = new Set<string>();
  for (const item of rawLots) {
    if (typeof item !== "string") {
      throw new AppError("INVALID_LOT_CODE", 400, "Every lot code must be a string");
    }
    const code = parseLotCode(item);
    if (seen.has(code)) {
      throw new AppError("INVALID_LOT_CODE", 400, `Duplicate lot code "${code}" in entry`, {
        duplicateLot: code,
      });
    }
    seen.add(code);
    normalized.push(code);
  }
  return normalized;
}

export function formatEntryLiteral(isoDate: string, lots: readonly string[]): string {
  const [year, month, day] = isoDate.split("-");
  const formattedDate = year && month && day ? `${day}/${month}/${year}` : isoDate;
  return `${formattedDate} LOTE ${lots.join(" y ")}`;
}
