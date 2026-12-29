package com.finpilot.onboarding.dto;

import com.finpilot.onboarding.model.EmploymentStatus;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.FinancialGoal;
import com.finpilot.onboarding.model.RiskTolerance;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OnboardingRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String countryCode,
        @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal monthlyIncome,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currencyCode,
        @NotNull EmploymentStatus employmentStatus,
        @Size(max = 100) String industry,
        @NotNull @Min(0) @Max(20) Integer dependentsCount,
        @NotNull ExperienceLevel experienceLevel,
        @NotNull RiskTolerance riskTolerance,
        @NotNull FinancialGoal primaryGoal,
        @NotNull Boolean monthlySummaryEnabled
) {
}
