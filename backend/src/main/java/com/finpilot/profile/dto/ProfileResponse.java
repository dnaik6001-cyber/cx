package com.finpilot.profile.dto;

import java.util.UUID;

public record ProfileResponse(
        UUID userId,
        String email,
        boolean emailVerified,
        String displayName,
        String timezone,
        String locale,
        boolean emailNotificationsEnabled
) {
}
