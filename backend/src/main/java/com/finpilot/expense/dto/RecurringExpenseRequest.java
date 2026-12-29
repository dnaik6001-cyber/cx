package com.finpilot.expense.dto;

import com.finpilot.expense.model.ExpenseCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RecurringExpenseRequest(
        @NotNull ExpenseCategory category,
        @NotBlank @Size(max = 120) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull LocalDate startDate,
        LocalDate endDate
) {}
