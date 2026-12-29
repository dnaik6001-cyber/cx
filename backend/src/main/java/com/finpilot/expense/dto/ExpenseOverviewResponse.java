package com.finpilot.expense.dto;

import java.util.List;

public record ExpenseOverviewResponse(
        String selectedMonth,
        String currencyCode,
        String selectedMonthTotal,
        List<CategoryExpenseTotal> categoryTotals,
        List<MonthlyExpenseTotal> monthlyTotals,
        List<ExpenseRecordResponse> recentExpenses,
        List<RecurringExpenseResponse> recurringSchedules
) {}
