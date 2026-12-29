export interface CategoryProgress {
  category: string;
  categoryName: string;
  limit: string;
  rollover: string;
  effectiveLimit: string;
  spent: string;
  remaining: string;
  percentUsed: string;
  status: 'ON_TRACK' | 'WARNING' | 'EXCEEDED';
}

export interface BudgetAlert {
  id: string;
  category: string | null;
  type: 'OVERALL' | 'CATEGORY';
  thresholdPercent: string;
  spentPercent: string;
  acknowledged: boolean;
}

export interface BudgetOverview {
  month: string;
  currencyCode: string;
  totalLimit: string;
  spent: string;
  remaining: string;
  percentUsed: string;
  status: 'ON_TRACK' | 'WARNING' | 'EXCEEDED';
  rolloverEnabled: boolean;
  alertThreshold: string;
  categories: CategoryProgress[];
  alerts: BudgetAlert[];
}
