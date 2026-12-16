export type EntryType = "hours" | "days";

export interface WorkEntry {
  readonly id: string;
  readonly userId: string;
  readonly workerFullName: string;
  readonly workerUsername: string;
  readonly entryType: EntryType;
  readonly workDate: string; // YYYY-MM-DD
  readonly lots: string[];
  readonly literalFormat: string; // DD/MM/YYYY LOTE A10 y B20
  readonly createdAt: string;
  readonly updatedAt: string;
}
