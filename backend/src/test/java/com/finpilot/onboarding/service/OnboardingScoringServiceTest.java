package com.finpilot.onboarding.service;

import com.finpilot.onboarding.model.EmploymentStatus;
import com.finpilot.onboarding.model.ExperienceCategory;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.RiskCategory;
import com.finpilot.onboarding.model.RiskTolerance;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OnboardingScoringServiceTest {

    private final OnboardingScoringService scoringService = new OnboardingScoringService();

    @Test
    void scoresConservativeBeginnerWithStableIncomeAndNoDependents() {
        ScoringResult result = scoringService.score(
                RiskTolerance.LOW,
                ExperienceLevel.BEGINNER,
                EmploymentStatus.SALARIED,
                0
        );

        assertEquals(0, result.toleranceScore());
        assertEquals(0, result.experienceScore());
        assertEquals(100, result.employmentStabilityScore());
        assertEquals(100, result.dependentsScore());
        assertEquals(30, result.riskScore());
        assertEquals(RiskCategory.CONSERVATIVE, result.riskCategory());
        assertEquals(ExperienceCategory.BEGINNER, result.experienceCategory());
    }

    @Test
    void scoresGrowthProfileAtTheUpperRiskThreshold() {
        ScoringResult result = scoringService.score(
                RiskTolerance.HIGH,
                ExperienceLevel.ADVANCED,
                EmploymentStatus.SALARIED,
                0
        );

        assertEquals(100, result.riskScore());
        assertEquals(RiskCategory.GROWTH, result.riskCategory());
        assertEquals(ExperienceCategory.ADVANCED, result.experienceCategory());
    }

    @Test
    void appliesFreelanceAndThreeDependentWeights() {
        ScoringResult result = scoringService.score(
                RiskTolerance.MODERATE,
                ExperienceLevel.INTERMEDIATE,
                EmploymentStatus.FREELANCE,
                3
        );

        assertEquals(40, result.employmentStabilityScore());
        assertEquals(20, result.dependentsScore());
        assertEquals(44, result.riskScore());
        assertEquals(RiskCategory.BALANCED, result.riskCategory());
    }
}
