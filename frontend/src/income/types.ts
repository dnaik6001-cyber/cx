export type IncomeSourceCode = 'SALARY' | 'FREELANCING' | 'BUSINESS' | 'RENTAL' | 'INTEREST';

export interface IncomeSource {
  code: IncomeSourceCode;
  name: string;
}

export interface IncomeRecord {
  id: string;
  source: IncomeSourceCode;
  sourceName: string;
  description: string;
  amount: string;
  currencyCode: string;
  incomeDate: string;
  recurring: boolean;
}

export interface RecurringIncome {
  id: string;
  source: IncomeSourceCode;
  sourceName: string;
  description: string;
  amount: string;
  currencyCode: string;
  startDate: string;
  endDate: string | null;
  active: boolean;
}

export interface IncomeOverview {
  selectedMonth: string;
  currencyCode: string;
  selectedMonthTotal: string;
  sourceTotals: Array<{
    source: IncomeSourceCode;
    sourceName: string;
    amount: string;
  }>;
  monthlyTotals: Array<{
    month: string;
    amount: string;
  }>;
  recentIncome: IncomeRecord[];
  recurringSchedules: RecurringIncome[];
}

export function isIncomeOverview(value: unknown): value is IncomeOverview {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.selectedMonth === 'string'
    && typeof candidate.currencyCode === 'string'
    && typeof candidate.selectedMonthTotal === 'string'
    && Array.isArray(candidate.sourceTotals)
    && Array.isArray(candidate.monthlyTotals)
    && Array.isArray(candidate.recentIncome)
    && Array.isArray(candidate.recurringSchedules);
}

export function isIncomeRecord(value: unknown): value is IncomeRecord {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.id === 'string'
    && typeof candidate.source === 'string'
    && typeof candidate.sourceName === 'string'
    && typeof candidate.description === 'string'
    && typeof candidate.amount === 'string'
    && typeof candidate.currencyCode === 'string'
    && typeof candidate.incomeDate === 'string'
    && typeof candidate.recurring === 'boolean';
}

export function isRecurringIncome(value: unknown): value is RecurringIncome {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.id === 'string'
    && typeof candidate.source === 'string'
    && typeof candidate.sourceName === 'string'
    && typeof candidate.description === 'string'
    && typeof candidate.amount === 'string'
    && typeof candidate.currencyCode === 'string'
    && typeof candidate.startDate === 'string'
    && (candidate.endDate === null || typeof candidate.endDate === 'string')
    && typeof candidate.active === 'boolean';
}

export function isIncomeSource(value: unknown): value is IncomeSource {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.code === 'string' && typeof candidate.name === 'string';
}
