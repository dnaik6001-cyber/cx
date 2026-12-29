package com.finpilot.income.dto;

import java.time.LocalDate;
import java.util.UUID;

public record IncomeRecordResponse(
        UUID id,
        String source,
        String sourceName,
        String description,
        String amount,
        String currencyCode,
        LocalDate incomeDate,
        boolean recurring
) {
}
