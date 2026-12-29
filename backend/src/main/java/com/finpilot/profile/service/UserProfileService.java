package com.finpilot.profile.service;

import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.profile.dto.ProfileResponse;
import com.finpilot.profile.dto.UpdateProfileRequest;
import com.finpilot.profile.entity.UserProfile;
import com.finpilot.profile.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

@Service
public class UserProfileService {

    private final UserProfileRepository profileRepository;

    public UserProfileService(UserProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {
        return toResponse(findProfile(userId));
    }

    @Transactional
    public ProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        String timezone;
        try {
            timezone = ZoneId.of(request.timezone().trim()).getId();
        } catch (DateTimeException exception) {
            throw new InvalidRequestException("Timezone must be a valid IANA time zone");
        }
        UserProfile profile = findProfile(userId);
        profile.update(
                request.displayName().trim(),
                timezone,
                Locale.forLanguageTag(request.locale()).toLanguageTag(),
                request.emailNotificationsEnabled()
        );
        return toResponse(profile);
    }

    private UserProfile findProfile(UUID userId) {
        return profileRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
    }

    private ProfileResponse toResponse(UserProfile profile) {
        var user = profile.getUser();
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.isEmailVerified(),
                profile.getDisplayName(),
                profile.getTimezone(),
                profile.getLocale(),
                profile.isEmailNotificationsEnabled()
        );
    }
}
