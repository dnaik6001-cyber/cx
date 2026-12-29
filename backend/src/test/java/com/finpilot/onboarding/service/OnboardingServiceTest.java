package com.finpilot.onboarding.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.onboarding.dto.OnboardingRequest;
import com.finpilot.onboarding.model.EmploymentStatus;
import com.finpilot.onboarding.model.ExperienceLevel;
import com.finpilot.onboarding.model.FinancialGoal;
import com.finpilot.onboarding.model.RiskCategory;
import com.finpilot.onboarding.model.RiskTolerance;
import com.finpilot.onboarding.repository.EmploymentDetailsRepository;
import com.finpilot.onboarding.repository.FinancialPreferencesRepository;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import com.finpilot.onboarding.repository.RiskProfileRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OnboardingServiceTest {

    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final FinancialProfileRepository financialProfileRepository = mock(FinancialProfileRepository.class);
    private final EmploymentDetailsRepository employmentRepository = mock(EmploymentDetailsRepository.class);
    private final FinancialPreferencesRepository preferencesRepository = mock(FinancialPreferencesRepository.class);
    private final RiskProfileRepository riskProfileRepository = mock(RiskProfileRepository.class);
    private final OnboardingService onboardingService = new OnboardingService(
            userRepository,
            financialProfileRepository,
            employmentRepository,
            preferencesRepository,
            riskProfileRepository,
            new OnboardingScoringService()
    );

    @Test
    void returnsIncompleteStateForAnAccountWithoutAnOnboardingProfile() {
        UUID userId = UUID.randomUUID();
        when(financialProfileRepository.findById(userId)).thenReturn(Optional.empty());

        var response = onboardingService.getOnboarding(userId);

        assertFalse(response.completed());
        assertEquals(null, response.monthlyIncome());
    }

    @Test
    void storesAndReturnsTheTokenUserOnboardingDataAndScores() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        var response = onboardingService.saveOnboarding(
                userId,
                new OnboardingRequest(
                        "in",
                        new BigDecimal("125000.50"),
                        "inr",
                        EmploymentStatus.SALARIED,
                        "Technology",
                        1,
                        ExperienceLevel.INTERMEDIATE,
                        RiskTolerance.MODERATE,
                        FinancialGoal.SAVE,
                        true
                )
        );

        assertTrue(response.completed());
        assertEquals("IN", response.countryCode());
        assertEquals("125000.50", response.monthlyIncome());
        assertEquals("INR", response.currencyCode());
        assertEquals(59, response.riskScore());
        assertEquals(RiskCategory.BALANCED, response.riskCategory());
        verify(financialProfileRepository).save(org.mockito.ArgumentMatchers.any());
        verify(employmentRepository).save(org.mockito.ArgumentMatchers.any());
        verify(preferencesRepository).save(org.mockito.ArgumentMatchers.any());
        verify(riskProfileRepository).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void doesNotAcceptAUserIdFromOnboardingPayload() {
        UUID tokenUserId = UUID.randomUUID();
        when(userRepository.findById(tokenUserId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> onboardingService.saveOnboarding(
                        tokenUserId,
                        new OnboardingRequest(
                                "US",
                                BigDecimal.ZERO,
                                "USD",
                                EmploymentStatus.STUDENT,
                                null,
                                0,
                                ExperienceLevel.BEGINNER,
                                RiskTolerance.LOW,
                                FinancialGoal.SAVE,
                                true
                        )
                )
        );
    }

    @Test
    void rejectsUnknownCurrencyCodes() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(
                InvalidRequestException.class,
                () -> onboardingService.saveOnboarding(
                        userId,
                        new OnboardingRequest(
                                "US",
                                BigDecimal.ZERO,
                                "ZZZ",
                                EmploymentStatus.STUDENT,
                                null,
                                0,
                                ExperienceLevel.BEGINNER,
                                RiskTolerance.LOW,
                                FinancialGoal.SAVE,
                                true
                        )
                )
        );
    }
}
