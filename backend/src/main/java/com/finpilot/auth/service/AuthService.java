package com.finpilot.auth.service;

import com.finpilot.auth.config.AuthProperties;
import com.finpilot.auth.dto.AuthResponse;
import com.finpilot.auth.dto.LoginRequest;
import com.finpilot.auth.dto.UserIdentity;
import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.entity.UserSession;
import com.finpilot.auth.exception.InvalidCredentialsException;
import com.finpilot.auth.exception.InvalidRefreshTokenException;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.auth.repository.UserSessionRepository;
import com.finpilot.auth.security.JwtService;
import com.finpilot.auth.security.TokenHasher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthProperties properties;
    private final UserAccountRepository userRepository;
    private final UserSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenHasher tokenHasher;
    private final String dummyPasswordHash;

    public AuthService(
            AuthProperties properties,
            UserAccountRepository userRepository,
            UserSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenHasher tokenHasher
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenHasher = tokenHasher;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public AuthSession login(LoginRequest request) {
        PasswordPolicy.validateBcryptLength(request.password());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserAccount user = userRepository.findForLoginByEmail(email)
                .orElseThrow(() -> {
                    passwordEncoder.matches(request.password(), dummyPasswordHash);
                    return new InvalidCredentialsException();
                });

        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            passwordEncoder.matches(request.password(), user.getPasswordHash());
            throw new InvalidCredentialsException();
        }

        boolean passwordMatches = passwordEncoder.matches(request.password(), user.getPasswordHash());
        if (!passwordMatches || !user.isEnabled()) {
            int nextFailedAttempts = user.getFailedLoginAttempts() + 1;
            Instant lockedUntil = nextFailedAttempts >= properties.maxFailedLoginAttempts()
                    ? now.plusSeconds(properties.lockoutDurationMinutes() * 60)
                    : null;
            user.recordFailedLogin(lockedUntil);
            userRepository.save(user);
            throw new InvalidCredentialsException();
        }
        if (!user.isEmailVerified()) {
            throw new InvalidCredentialsException();
        }

        user.resetFailedLogins();
        return createSession(user, now);
    }

    @Transactional
    public AuthSession refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }

        Instant now = Instant.now();
        UserSession session = sessionRepository
                .findActiveForRefresh(tokenHasher.hash(refreshToken), now)
                .orElseThrow(InvalidRefreshTokenException::new);
        UserAccount user = session.getUser();
        if (!user.isEnabled() || !user.isEmailVerified()) {
            throw new InvalidRefreshTokenException();
        }

        String rotatedToken = tokenHasher.newToken();
        Instant expiresAt = now.plusSeconds(properties.refreshTokenTtlSeconds());
        session.rotate(tokenHasher.hash(rotatedToken), expiresAt);
        return new AuthSession(
                createResponse(user),
                rotatedToken,
                properties.refreshTokenTtlSeconds()
        );
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            sessionRepository.deleteByRefreshTokenHash(tokenHasher.hash(refreshToken));
        }
    }

    private AuthSession createSession(UserAccount user, Instant now) {
        String refreshToken = tokenHasher.newToken();
        Instant expiresAt = now.plusSeconds(properties.refreshTokenTtlSeconds());
        sessionRepository.save(new UserSession(user, tokenHasher.hash(refreshToken), expiresAt));
        return new AuthSession(createResponse(user), refreshToken, properties.refreshTokenTtlSeconds());
    }

    private AuthResponse createResponse(UserAccount user) {
        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
        return new AuthResponse(
                jwtService.issueAccessToken(user),
                "Bearer",
                properties.accessTokenTtlSeconds(),
                new UserIdentity(user.getId(), user.getEmail(), roles)
        );
    }

}
