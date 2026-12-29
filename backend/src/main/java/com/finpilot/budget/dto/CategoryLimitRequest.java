package com.finpilot.budget.dto;

import com.finpilot.expense.model.ExpenseCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CategoryLimitRequest(
        @NotNull ExpenseCategory category,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal limit
) {}
