package com.finpilot.auth.service;

import com.finpilot.auth.dto.EmailRequest;
import com.finpilot.auth.dto.RegisterRequest;
import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.entity.UserActionToken;
import com.finpilot.auth.exception.InvalidActionTokenException;
import com.finpilot.auth.exception.InvalidCurrentPasswordException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import com.finpilot.auth.repository.RoleRepository;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.auth.repository.UserActionTokenRepository;
import com.finpilot.auth.repository.UserSessionRepository;
import com.finpilot.auth.security.TokenHasher;
import com.finpilot.profile.entity.UserProfile;
import com.finpilot.profile.repository.UserProfileRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountLifecycleService {

    private static final long EMAIL_VERIFICATION_TTL_SECONDS = 24 * 60 * 60;
    private static final long PASSWORD_RESET_TTL_SECONDS = 60 * 60;
    private static final String GENERIC_EMAIL_MESSAGE =
            "If the account is eligible, instructions will be sent to its email address.";

    private final UserAccountRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserSessionRepository sessionRepository;
    private final RoleRepository roleRepository;
    private final UserActionTokenRepository actionTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenHasher tokenHasher;
    private final AccountMailService mailService;

    public AccountLifecycleService(
            UserAccountRepository userRepository,
            UserProfileRepository profileRepository,
            UserSessionRepository sessionRepository,
            RoleRepository roleRepository,
            UserActionTokenRepository actionTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenHasher tokenHasher,
            AccountMailService mailService
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.sessionRepository = sessionRepository;
        this.roleRepository = roleRepository;
        this.actionTokenRepository = actionTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenHasher = tokenHasher;
        this.mailService = mailService;
    }

    @Transactional
    public String register(RegisterRequest request) {
        PasswordPolicy.validateNewPassword(request.password());
        String email = normalizeEmail(request.email());
        UserAccount user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            if (!user.isEmailVerified() && user.isEnabled()) {
                issueEmailVerification(user);
            }
            return GENERIC_EMAIL_MESSAGE;
        }

        Role userRole = roleRepository.findById("USER")
                .orElseThrow(() -> new IllegalStateException("USER role is missing from the database"));
        user = new UserAccount(email, passwordEncoder.encode(request.password()));
        user.addRole(userRole);
        userRepository.save(user);
        profileRepository.save(new UserProfile(user, request.displayName().trim()));
        issueEmailVerification(user);
        return GENERIC_EMAIL_MESSAGE;
    }

    @Transactional
    public String resendVerification(EmailRequest request) {
        userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(user -> user.isEnabled() && !user.isEmailVerified())
                .ifPresent(this::issueEmailVerification);
        return GENERIC_EMAIL_MESSAGE;
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        UserActionToken token = findActiveToken(rawToken, UserActionToken.Purpose.EMAIL_VERIFICATION);
        token.getUser().markEmailVerified();
        token.consume();
    }

    @Transactional
    public String requestPasswordReset(EmailRequest request) {
        userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(user -> user.isEnabled() && user.isEmailVerified())
                .ifPresent(user -> {
                    String rawToken = createToken(user, UserActionToken.Purpose.PASSWORD_RESET,
                            PASSWORD_RESET_TTL_SECONDS);
                    mailService.sendPasswordReset(user.getEmail(), rawToken);
                });
        return GENERIC_EMAIL_MESSAGE;
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        PasswordPolicy.validateNewPassword(newPassword);
        UserActionToken token = findActiveToken(rawToken, UserActionToken.Purpose.PASSWORD_RESET);
        UserAccount user = token.getUser();
        user.changePassword(passwordEncoder.encode(newPassword));
        token.consume();
        sessionRepository.deleteAllForUser(user.getId());
    }

    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        PasswordPolicy.validateBcryptLength(currentPassword);
        PasswordPolicy.validateNewPassword(newPassword);
        UserAccount user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        sessionRepository.deleteAllForUser(userId);
    }

    private void issueEmailVerification(UserAccount user) {
        String rawToken = createToken(
                user,
                UserActionToken.Purpose.EMAIL_VERIFICATION,
                EMAIL_VERIFICATION_TTL_SECONDS
        );
        mailService.sendVerification(user.getEmail(), rawToken);
    }

    private String createToken(UserAccount user, UserActionToken.Purpose purpose, long ttlSeconds) {
        actionTokenRepository.deleteAllForUserAndPurpose(user.getId(), purpose);
        String rawToken = tokenHasher.newToken();
        actionTokenRepository.save(new UserActionToken(
                user,
                purpose,
                tokenHasher.hash(rawToken),
                Instant.now().plusSeconds(ttlSeconds)
        ));
        return rawToken;
    }

    private UserActionToken findActiveToken(String rawToken, UserActionToken.Purpose purpose) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidActionTokenException();
        }
        return actionTokenRepository
                .findActiveForUpdate(tokenHasher.hash(rawToken), purpose, Instant.now())
                .orElseThrow(InvalidActionTokenException::new);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
