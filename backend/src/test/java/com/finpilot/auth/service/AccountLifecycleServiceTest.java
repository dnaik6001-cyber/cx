package com.finpilot.auth.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.entity.UserActionToken;
import com.finpilot.auth.exception.InvalidActionTokenException;
import com.finpilot.auth.repository.RoleRepository;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.auth.repository.UserActionTokenRepository;
import com.finpilot.auth.repository.UserSessionRepository;
import com.finpilot.auth.security.TokenHasher;
import com.finpilot.profile.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountLifecycleServiceTest {

    private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
    private final UserProfileRepository profileRepository = mock(UserProfileRepository.class);
    private final UserSessionRepository sessionRepository = mock(UserSessionRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserActionTokenRepository actionTokenRepository = mock(UserActionTokenRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final TokenHasher tokenHasher = new TokenHasher();
    private final AccountMailService mailService = mock(AccountMailService.class);
    private AccountLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        lifecycleService = new AccountLifecycleService(
                userRepository,
                profileRepository,
                sessionRepository,
                roleRepository,
                actionTokenRepository,
                passwordEncoder,
                tokenHasher,
                mailService
        );
    }

    @Test
    void resetConsumesTokenChangesPasswordAndRevokesSessions() {
        UUID userId = UUID.randomUUID();
        String rawToken = tokenHasher.newToken();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        UserActionToken token = new UserActionToken(
                user,
                UserActionToken.Purpose.PASSWORD_RESET,
                tokenHasher.hash(rawToken),
                Instant.now().plusSeconds(60)
        );
        when(actionTokenRepository.findActiveForUpdate(
                eq(tokenHasher.hash(rawToken)),
                eq(UserActionToken.Purpose.PASSWORD_RESET),
                any(Instant.class)
        )).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("a-long-enough-new-password")).thenReturn("new-password-hash");

        lifecycleService.resetPassword(rawToken, "a-long-enough-new-password");

        verify(user).changePassword("new-password-hash");
        verify(sessionRepository).deleteAllForUser(userId);
    }

    @Test
    void rejectsExpiredOrPreviouslyConsumedActionToken() {
        when(actionTokenRepository.findActiveForUpdate(
                any(String.class),
                eq(UserActionToken.Purpose.EMAIL_VERIFICATION),
                any(Instant.class)
        )).thenReturn(Optional.empty());

        assertThrows(
                InvalidActionTokenException.class,
                () -> lifecycleService.verifyEmail("expired-or-consumed-token")
        );
    }
}
