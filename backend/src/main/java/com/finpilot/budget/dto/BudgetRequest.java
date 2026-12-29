package com.finpilot.budget.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record BudgetRequest(
        @NotNull YearMonth month,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal totalLimit,
        boolean rolloverEnabled,
        @DecimalMin("1.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal alertThreshold,
        @NotNull @Size(max = 10) @Valid List<CategoryLimitRequest> categories
) {}
