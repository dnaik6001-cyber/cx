package com.finpilot.auth.service;

import com.finpilot.auth.dto.AuthResponse;

public record AuthSession(AuthResponse response, String refreshToken, long refreshTokenTtlSeconds) {
}
