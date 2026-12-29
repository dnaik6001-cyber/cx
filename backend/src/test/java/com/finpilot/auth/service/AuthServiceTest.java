package com.finpilot.auth.service;

import com.finpilot.auth.config.AuthProperties;
import com.finpilot.auth.dto.LoginRequest;
import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.entity.UserSession;
import com.finpilot.auth.exception.InvalidCredentialsException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.auth.repository.UserSessionRepository;
import com.finpilot.auth.security.JwtService;
import com.finpilot.auth.security.TokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final AuthProperties properties = new AuthProperties(
            "0123456789abcdef0123456789abcdef",
            900,
            2_592_000,
            false,
            "Strict",
            "http://localhost:5173",
            5,
            15
    );
    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final UserSessionRepository sessionRepository = mock(UserSessionRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final TokenHasher tokenHasher = new TokenHasher();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("dummy-password-hash");
        authService = new AuthService(
                properties,
                userRepository,
                sessionRepository,
                passwordEncoder,
                jwtService,
                tokenHasher
        );
    }

    @Test
    void locksAccountAfterConfiguredNumberOfFailedLogins() {
        UserAccount user = new UserAccount("local@example.test", "stored-password-hash");
        when(userRepository.findForLoginByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), eq("stored-password-hash"))).thenReturn(false);

        for (int attempt = 0; attempt < properties.maxFailedLoginAttempts(); attempt++) {
            assertThrows(
                    InvalidCredentialsException.class,
                    () -> authService.login(new LoginRequest(user.getEmail(), "incorrect-password"))
            );
        }

        assertEquals(properties.maxFailedLoginAttempts(), user.getFailedLoginAttempts());
        assertNotNull(user.getLockedUntil());
        verify(userRepository, times(properties.maxFailedLoginAttempts())).save(user);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest(user.getEmail(), "incorrect-password"))
        );
        assertEquals(properties.maxFailedLoginAttempts(), user.getFailedLoginAttempts());
        verify(userRepository, times(properties.maxFailedLoginAttempts())).save(user);
    }

    @Test
    void correctPasswordForUnverifiedAccountDoesNotCountAsFailedLogin() {
        UserAccount user = authenticatedUser();
        when(user.isEmailVerified()).thenReturn(false);
        when(userRepository.findForLoginByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", user.getPasswordHash())).thenReturn(true);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest(user.getEmail(), "correct-password"))
        );

        assertEquals(0, user.getFailedLoginAttempts());
    }

    @Test
    void storesOnlyHashedRefreshTokenWhenLoginSucceeds() {
        UserAccount user = authenticatedUser();
        when(userRepository.findForLoginByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "stored-password-hash")).thenReturn(true);
        when(jwtService.issueAccessToken(user)).thenReturn("signed-access-token");

        AuthSession session = authService.login(new LoginRequest(user.getEmail(), "correct-password"));
        var savedSession = forClass(UserSession.class);
        verify(sessionRepository).save(savedSession.capture());

        assertEquals("signed-access-token", session.response().accessToken());
        assertNotEquals(session.refreshToken(), savedSession.getValue().getRefreshTokenHash());
        assertEquals(64, savedSession.getValue().getRefreshTokenHash().length());
    }

    @Test
    void rotatesRefreshTokenAndPersistsOnlyItsHash() throws Exception {
        UserAccount user = authenticatedUser();
        UserSession session = new UserSession(user, "previous-hash", Instant.now().plusSeconds(60));
        when(sessionRepository.findActiveForRefresh(anyString(), any(Instant.class)))
                .thenReturn(Optional.of(session));
        when(jwtService.issueAccessToken(user)).thenReturn("refreshed-access-token");

        AuthSession refreshed = authService.refresh("previous-refresh-token");

        assertEquals("refreshed-access-token", refreshed.response().accessToken());
        assertNotEquals("previous-hash", session.getRefreshTokenHash());
        assertNotEquals(refreshed.refreshToken(), session.getRefreshTokenHash());
        assertEquals(sha256(refreshed.refreshToken()), session.getRefreshTokenHash());
    }

    private UserAccount authenticatedUser() {
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getEmail()).thenReturn("local@example.test");
        when(user.getPasswordHash()).thenReturn("stored-password-hash");
        when(user.isEnabled()).thenReturn(true);
        when(user.isEmailVerified()).thenReturn(true);
        when(user.getRoles()).thenReturn(Set.of(new Role("USER")));
        return user;
    }

    private String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
