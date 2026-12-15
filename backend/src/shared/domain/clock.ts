export interface YearMonth {
  readonly year: number;
  readonly month: number; // 1-12
}

export interface Clock {
  now(): Date;
  todayIso(): string;
  currentYearMonth(): YearMonth;
}

export class TimezoneClock implements Clock {
  private readonly formatter: Intl.DateTimeFormat;

  constructor(timeZone: string) {
    this.formatter = new Intl.DateTimeFormat("en-CA", {
      timeZone,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    });
  }

  now(): Date {
    return new Date();
  }

  todayIso(): string {
    const parts = this.formatter.formatToParts(this.now());
    const year = parts.find((p) => p.type === "year")?.value ?? "1970";
    const month = parts.find((p) => p.type === "month")?.value ?? "01";
    const day = parts.find((p) => p.type === "day")?.value ?? "01";
    return `${year}-${month}-${day}`;
  }

  currentYearMonth(): YearMonth {
    const [yearRaw, monthRaw] = this.todayIso().split("-");
    return {
      year: Number.parseInt(yearRaw ?? "1970", 10),
      month: Number.parseInt(monthRaw ?? "1", 10),
    };
  }
}
