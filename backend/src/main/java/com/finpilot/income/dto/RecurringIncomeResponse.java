package com.finpilot.income.dto;

import java.time.LocalDate;
import java.util.UUID;

public record RecurringIncomeResponse(
        UUID id,
        String source,
        String sourceName,
        String description,
        String amount,
        String currencyCode,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}
