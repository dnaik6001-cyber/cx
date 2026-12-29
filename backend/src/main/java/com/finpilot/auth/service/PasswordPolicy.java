package com.finpilot.auth.service;

import com.finpilot.auth.exception.InvalidRequestException;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void validateNewPassword(String password) {
        if (password.codePointCount(0, password.length()) < 12) {
            throw new InvalidRequestException("Password must be at least 12 characters long");
        }
        validateBcryptLength(password);
    }

    public static void validateBcryptLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidRequestException("Password must be 72 UTF-8 bytes or fewer");
        }
    }
}
