package com.finpilot.budget.dto;

import java.util.List;

public record BudgetOverviewResponse(
        String month,
        String currencyCode,
        String totalLimit,
        String spent,
        String remaining,
        String percentUsed,
        String status,
        boolean rolloverEnabled,
        String alertThreshold,
        List<CategoryProgressResponse> categories,
        List<BudgetAlertResponse> alerts
) {}
