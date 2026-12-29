package com.finpilot.onboarding.service;

import com.finpilot.onboarding.model.ExperienceCategory;
import com.finpilot.onboarding.model.RiskCategory;

public record ScoringResult(
        int experienceScore,
        ExperienceCategory experienceCategory,
        int toleranceScore,
        int employmentStabilityScore,
        int dependentsScore,
        int riskScore,
        RiskCategory riskCategory
) {
}
