package com.finpilot.income.dto;

import java.util.List;

public record IncomeOverviewResponse(
        String selectedMonth,
        String currencyCode,
        String selectedMonthTotal,
        List<IncomeSourceTotal> sourceTotals,
        List<MonthlyIncomeTotal> monthlyTotals,
        List<IncomeRecordResponse> recentIncome,
        List<RecurringIncomeResponse> recurringSchedules
) {
}
