package com.finpilot.profile.controller;

import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.profile.dto.ProfileResponse;
import com.finpilot.profile.dto.UpdateProfileRequest;
import com.finpilot.profile.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/account/profile")
public class UserProfileController {

    private final UserProfileService profileService;

    public UserProfileController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse getProfile(@AuthenticationPrincipal AccessTokenPrincipal principal) {
        return profileService.getProfile(principal.userId());
    }

    @PutMapping
    public ProfileResponse updateProfile(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return profileService.updateProfile(principal.userId(), request);
    }
}
