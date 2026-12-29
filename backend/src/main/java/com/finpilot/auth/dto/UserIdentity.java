package com.finpilot.auth.dto;

import java.util.List;
import java.util.UUID;

public record UserIdentity(UUID id, String email, List<String> roles) {
}
