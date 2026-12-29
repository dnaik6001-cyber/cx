package com.finpilot.onboarding.controller;

import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.onboarding.dto.OnboardingRequest;
import com.finpilot.onboarding.dto.OnboardingResponse;
import com.finpilot.onboarding.service.OnboardingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/onboarding")
public class OnboardingController {

    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @GetMapping
    public OnboardingResponse getOnboarding(@AuthenticationPrincipal AccessTokenPrincipal principal) {
        return onboardingService.getOnboarding(principal.userId());
    }

    @PutMapping
    public OnboardingResponse saveOnboarding(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @Valid @RequestBody OnboardingRequest request
    ) {
        return onboardingService.saveOnboarding(principal.userId(), request);
    }
}
