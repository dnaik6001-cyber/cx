export type ExpenseCategoryCode =
  | 'HOUSING' | 'FOOD' | 'TRANSPORT' | 'UTILITIES' | 'HEALTH'
  | 'EDUCATION' | 'ENTERTAINMENT' | 'SHOPPING' | 'TRAVEL' | 'OTHER';

export interface ExpenseCategory {
  code: ExpenseCategoryCode;
  name: string;
}

export interface ExpenseRecord {
  id: string;
  category: ExpenseCategoryCode;
  categoryName: string;
  description: string;
  amount: string;
  currencyCode: string;
  expenseDate: string;
  recurring: boolean;
}

export interface RecurringExpense {
  id: string;
  category: ExpenseCategoryCode;
  categoryName: string;
  description: string;
  amount: string;
  currencyCode: string;
  startDate: string;
  endDate: string | null;
  active: boolean;
}

export interface ExpenseOverview {
  selectedMonth: string;
  currencyCode: string;
  selectedMonthTotal: string;
  categoryTotals: Array<{ category: ExpenseCategoryCode; categoryName: string; amount: string }>;
  monthlyTotals: Array<{ month: string; amount: string }>;
  recentExpenses: ExpenseRecord[];
  recurringSchedules: RecurringExpense[];
}
