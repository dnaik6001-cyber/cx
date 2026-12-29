package com.finpilot.onboarding.service;

import com.finpilot.onboarding.model.EmploymentStatus;
import com.finpilot.onboarding.model.ExperienceCategory;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.RiskCategory;
import com.finpilot.onboarding.model.RiskTolerance;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class OnboardingScoringService {

    public ScoringResult score(
            RiskTolerance riskTolerance,
            ExperienceLevel experienceLevel,
            EmploymentStatus employmentStatus,
            int dependentsCount
    ) {
        int experienceScore = switch (experienceLevel) {
            case BEGINNER -> 0;
            case INTERMEDIATE -> 50;
            case ADVANCED -> 100;
        };
        ExperienceCategory experienceCategory = switch (experienceScore) {
            case 0 -> ExperienceCategory.BEGINNER;
            case 50 -> ExperienceCategory.INTERMEDIATE;
            default -> ExperienceCategory.ADVANCED;
        };
        int toleranceScore = switch (riskTolerance) {
            case LOW -> 0;
            case MODERATE -> 50;
            case HIGH -> 100;
        };
        int employmentStabilityScore = switch (employmentStatus) {
            case SALARIED, RETIRED -> 100;
            case BUSINESS_OWNER, SELF_EMPLOYED -> 60;
            case FREELANCE, CONTRACT -> 40;
            case UNEMPLOYED, STUDENT -> 20;
        };
        int dependentsScore = dependentsCount == 0 ? 100 : dependentsCount <= 2 ? 60 : 20;
        int riskScore = BigDecimal.valueOf(toleranceScore).multiply(new BigDecimal("0.50"))
                .add(BigDecimal.valueOf(experienceScore).multiply(new BigDecimal("0.20")))
                .add(BigDecimal.valueOf(employmentStabilityScore).multiply(new BigDecimal("0.15")))
                .add(BigDecimal.valueOf(dependentsScore).multiply(new BigDecimal("0.15")))
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();
        RiskCategory riskCategory = riskScore <= 39
                ? RiskCategory.CONSERVATIVE
                : riskScore <= 69 ? RiskCategory.BALANCED : RiskCategory.GROWTH;

        return new ScoringResult(
                experienceScore,
                experienceCategory,
                toleranceScore,
                employmentStabilityScore,
                dependentsScore,
                riskScore,
                riskCategory
        );
    }
}
