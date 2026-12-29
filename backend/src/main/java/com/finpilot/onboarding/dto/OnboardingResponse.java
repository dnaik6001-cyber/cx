package com.finpilot.onboarding.dto;

import com.finpilot.onboarding.model.EmploymentStatus;
import com.finpilot.onboarding.model.ExperienceCategory;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.FinancialGoal;
import com.finpilot.onboarding.model.RiskCategory;
import com.finpilot.onboarding.model.RiskTolerance;

public record OnboardingResponse(
        boolean completed,
        String countryCode,
        String monthlyIncome,
        String currencyCode,
        EmploymentStatus employmentStatus,
        String industry,
        Integer dependentsCount,
        ExperienceLevel experienceLevel,
        int experienceScore,
        ExperienceCategory experienceCategory,
        RiskTolerance riskTolerance,
        int toleranceScore,
        int employmentStabilityScore,
        int dependentsScore,
        int riskScore,
        RiskCategory riskCategory,
        FinancialGoal primaryGoal,
        Boolean monthlySummaryEnabled
) {

    public static OnboardingResponse incomplete() {
        return new OnboardingResponse(
                false, null, null, null, null, null, null, null,
                0, null, null, 0, 0, 0, 0, null, null, null
        );
    }
}
