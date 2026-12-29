package com.finpilot.expense.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ExpenseRecordResponse(
        UUID id,
        String category,
        String categoryName,
        String description,
        String amount,
        String currencyCode,
        LocalDate expenseDate,
        boolean recurring
) {}
