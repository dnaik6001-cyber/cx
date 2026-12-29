package com.finpilot.onboarding.service;

import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.auth.entity.UserAccount;
import com.finpilot.onboarding.dto.OnboardingRequest;
import com.finpilot.onboarding.dto.OnboardingResponse;
import com.finpilot.onboarding.entity.EmploymentDetails;
import com.finpilot.onboarding.entity.FinancialPreferences;
import com.finpilot.onboarding.entity.FinancialProfile;
import com.finpilot.onboarding.entity.RiskProfile;
import com.finpilot.onboarding.repository.EmploymentDetailsRepository;
import com.finpilot.onboarding.repository.FinancialPreferencesRepository;
import com.finpilot.onboarding.repository.FinancialProfileRepository;
import com.finpilot.onboarding.repository.RiskProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Currency;
import java.util.Set;
import java.util.UUID;

@Service
public class OnboardingService {

    private static final Set<String> ISO_COUNTRY_CODES = Set.of(Locale.getISOCountries());
    private static final Set<String> ISO_CURRENCY_CODES = Currency.getAvailableCurrencies().stream()
            .map(Currency::getCurrencyCode)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

    private final UserAccountRepository userRepository;
    private final FinancialProfileRepository financialProfileRepository;
    private final EmploymentDetailsRepository employmentDetailsRepository;
    private final FinancialPreferencesRepository preferencesRepository;
    private final RiskProfileRepository riskProfileRepository;
    private final OnboardingScoringService scoringService;

    public OnboardingService(
            UserAccountRepository userRepository,
            FinancialProfileRepository financialProfileRepository,
            EmploymentDetailsRepository employmentDetailsRepository,
            FinancialPreferencesRepository preferencesRepository,
            RiskProfileRepository riskProfileRepository,
            OnboardingScoringService scoringService
    ) {
        this.userRepository = userRepository;
        this.financialProfileRepository = financialProfileRepository;
        this.employmentDetailsRepository = employmentDetailsRepository;
        this.preferencesRepository = preferencesRepository;
        this.riskProfileRepository = riskProfileRepository;
        this.scoringService = scoringService;
    }

    @Transactional(readOnly = true)
    public OnboardingResponse getOnboarding(UUID userId) {
        return financialProfileRepository.findById(userId)
                .map(financialProfile -> {
                    EmploymentDetails employment = employmentDetailsRepository.findById(userId)
                            .orElseThrow(() -> new IllegalStateException("Onboarding data is incomplete"));
                    FinancialPreferences preferences = preferencesRepository.findById(userId)
                            .orElseThrow(() -> new IllegalStateException("Onboarding data is incomplete"));
                    RiskProfile riskProfile = riskProfileRepository.findById(userId)
                            .orElseThrow(() -> new IllegalStateException("Onboarding data is incomplete"));
                    return toResponse(financialProfile, employment, preferences, riskProfile);
                })
                .orElseGet(OnboardingResponse::incomplete);
    }

    @Transactional
    public OnboardingResponse saveOnboarding(UUID userId, OnboardingRequest request) {
        UserAccount user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        String countryCode = request.countryCode().trim().toUpperCase(Locale.ROOT);
        String currencyCode = request.currencyCode().trim().toUpperCase(Locale.ROOT);
        if (!ISO_COUNTRY_CODES.contains(countryCode)) {
            throw new InvalidRequestException(
                    "Country code must be a valid ISO 3166-1 alpha-2 code"
            );
        }
        if (!ISO_CURRENCY_CODES.contains(currencyCode)) {
            throw new InvalidRequestException(
                    "Currency code must be a valid ISO 4217 code"
            );
        }
        String industry = request.industry() == null || request.industry().isBlank()
                ? null
                : request.industry().trim();

        FinancialProfile financialProfile = financialProfileRepository.findById(userId)
                .orElseGet(() -> new FinancialProfile(user));
        financialProfile.update(
                countryCode,
                request.monthlyIncome(),
                currencyCode,
                request.dependentsCount()
        );

        EmploymentDetails employment = employmentDetailsRepository.findById(userId)
                .orElseGet(() -> new EmploymentDetails(user));
        employment.update(request.employmentStatus(), industry);

        FinancialPreferences preferences = preferencesRepository.findById(userId)
                .orElseGet(() -> new FinancialPreferences(user));
        preferences.update(request.primaryGoal(), request.monthlySummaryEnabled());

        ScoringResult scoring = scoringService.score(
                request.riskTolerance(),
                request.experienceLevel(),
                request.employmentStatus(),
                request.dependentsCount()
        );
        RiskProfile riskProfile = riskProfileRepository.findById(userId)
                .orElseGet(() -> new RiskProfile(user));
        riskProfile.update(request.experienceLevel(), request.riskTolerance(), scoring);

        financialProfileRepository.save(financialProfile);
        employmentDetailsRepository.save(employment);
        preferencesRepository.save(preferences);
        riskProfileRepository.save(riskProfile);
        return toResponse(financialProfile, employment, preferences, riskProfile);
    }

    private OnboardingResponse toResponse(
            FinancialProfile financialProfile,
            EmploymentDetails employment,
            FinancialPreferences preferences,
            RiskProfile riskProfile
    ) {
        return new OnboardingResponse(
                true,
                financialProfile.getCountryCode(),
                financialProfile.getMonthlyIncome().toPlainString(),
                financialProfile.getCurrencyCode(),
                employment.getEmploymentStatus(),
                employment.getIndustry(),
                financialProfile.getDependentsCount(),
                riskProfile.getExperienceLevel(),
                riskProfile.getExperienceScore(),
                riskProfile.getExperienceCategory(),
                riskProfile.getRiskTolerance(),
                riskProfile.getToleranceScore(),
                riskProfile.getEmploymentStabilityScore(),
                riskProfile.getDependentsScore(),
                riskProfile.getRiskScore(),
                riskProfile.getRiskCategory(),
                preferences.getPrimaryGoal(),
                preferences.isMonthlySummaryEnabled()
        );
    }
}
