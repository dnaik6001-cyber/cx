package com.finpilot.expense.dto;

import java.time.LocalDate;
import java.util.UUID;

public record RecurringExpenseResponse(
        UUID id,
        String category,
        String categoryName,
        String description,
        String amount,
        String currencyCode,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {}
