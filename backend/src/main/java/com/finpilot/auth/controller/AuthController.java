package com.finpilot.auth.controller;

import com.finpilot.auth.config.AuthProperties;
import com.finpilot.auth.dto.ActionTokenRequest;
import com.finpilot.auth.dto.AuthResponse;
import com.finpilot.auth.dto.ChangePasswordRequest;
import com.finpilot.auth.dto.EmailRequest;
import com.finpilot.auth.dto.LoginRequest;
import com.finpilot.auth.dto.MessageResponse;
import com.finpilot.auth.dto.RegisterRequest;
import com.finpilot.auth.dto.ResetPasswordRequest;
import com.finpilot.auth.dto.UserIdentity;
import com.finpilot.auth.security.AccessTokenPrincipal;
import com.finpilot.auth.service.AccountLifecycleService;
import com.finpilot.auth.service.AuthService;
import com.finpilot.auth.service.AuthSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "finpilot_refresh";

    private final AuthService authService;
    private final AccountLifecycleService accountLifecycleService;
    private final AuthProperties properties;

    public AuthController(
            AuthService authService,
            AccountLifecycleService accountLifecycleService,
            AuthProperties properties
    ) {
        this.authService = authService;
        this.accountLifecycleService = accountLifecycleService;
        this.properties = properties;
    }

    @PostMapping("/register")
    public ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new MessageResponse(accountLifecycleService.register(request)));
    }

    @PostMapping("/verify-email")
    public MessageResponse verifyEmail(@Valid @RequestBody ActionTokenRequest request) {
        accountLifecycleService.verifyEmail(request.token());
        return new MessageResponse("Email verified. You can sign in now.");
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<MessageResponse> resendVerification(@Valid @RequestBody EmailRequest request) {
        return emailResponse(accountLifecycleService.resendVerification(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody EmailRequest request) {
        return emailResponse(accountLifecycleService.requestPasswordReset(request));
    }

    @PostMapping("/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        accountLifecycleService.resetPassword(request.token(), request.newPassword());
        return new MessageResponse("Password reset. Sign in with your new password.");
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal AccessTokenPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        accountLifecycleService.changePassword(
                principal.userId(),
                request.currentPassword(),
                request.newPassword()
        );
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
                .build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return sessionResponse(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken
    ) {
        return sessionResponse(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken
    ) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
                .build();
    }

    @GetMapping("/me")
    public UserIdentity currentUser(@AuthenticationPrincipal AccessTokenPrincipal principal) {
        return new UserIdentity(principal.userId(), principal.email(), principal.roles());
    }

    private ResponseEntity<AuthResponse> sessionResponse(AuthSession session) {
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshCookie(session.refreshToken(), Duration.ofSeconds(session.refreshTokenTtlSeconds()))
                                .toString()
                )
                .body(session.response());
    }

    private ResponseEntity<MessageResponse> emailResponse(String message) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new MessageResponse(message));
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(properties.refreshCookieSecure())
                .sameSite(properties.refreshCookieSameSite())
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .build();
    }
}
