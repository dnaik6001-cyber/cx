package com.finpilot.auth.security;

import java.util.List;
import java.util.UUID;

public record AccessTokenPrincipal(UUID userId, String email, List<String> roles) {
}
