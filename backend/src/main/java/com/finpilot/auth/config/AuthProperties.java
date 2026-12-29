package com.finpilot.auth.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "finpilot.auth")
public record AuthProperties(
        @NotBlank String jwtSecret,
        @Min(60) long accessTokenTtlSeconds,
        @Min(600) long refreshTokenTtlSeconds,
        boolean refreshCookieSecure,
        @Pattern(regexp = "Strict|Lax|None") String refreshCookieSameSite,
        @NotBlank String frontendOrigin,
        @Min(1) int maxFailedLoginAttempts,
        @Min(1) long lockoutDurationMinutes
) {
    public AuthProperties {
        if ("None".equals(refreshCookieSameSite) && !refreshCookieSecure) {
            throw new IllegalArgumentException("SameSite=None requires secure refresh cookies");
        }
    }
}
