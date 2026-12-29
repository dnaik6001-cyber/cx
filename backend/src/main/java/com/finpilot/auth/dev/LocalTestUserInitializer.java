package com.finpilot.auth.dev;

import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.repository.RoleRepository;
import com.finpilot.auth.repository.UserAccountRepository;
import com.finpilot.profile.entity.UserProfile;
import com.finpilot.profile.repository.UserProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Component
@Profile("local")
@ConditionalOnProperty(prefix = "finpilot.local-test-user", name = "enabled", havingValue = "true")
public class LocalTestUserInitializer implements ApplicationRunner {

    private final UserAccountRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public LocalTestUserInitializer(
            UserAccountRepository userRepository,
            RoleRepository roleRepository,
            UserProfileRepository profileRepository,
            PasswordEncoder passwordEncoder,
            @Value("${LOCAL_TEST_USER_EMAIL}") String email,
            @Value("${LOCAL_TEST_USER_PASSWORD}") String password
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        int emailSeparator = normalizedEmail.indexOf('@');
        if (emailSeparator <= 0
                || emailSeparator == normalizedEmail.length() - 1
                || normalizedEmail.length() > 320
                || password.codePointCount(0, password.length()) < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "Local test user requires a valid email and a password of at least 12 characters "
                            + "and at most 72 UTF-8 bytes"
            );
        }
        var existingUser = userRepository.findByEmail(normalizedEmail);
        if (existingUser.isPresent()) {
            UserAccount user = existingUser.get();
            user.markEmailVerified();
            if (profileRepository.findById(user.getId()).isEmpty()) {
                profileRepository.save(new UserProfile(user, displayNameFor(normalizedEmail)));
            }
            return;
        }

        Role userRole = roleRepository.findById("USER")
                .orElseThrow(() -> new IllegalStateException("USER role is missing from the database"));
        UserAccount user = new UserAccount(normalizedEmail, passwordEncoder.encode(password));
        user.addRole(userRole);
        user.markEmailVerified();
        userRepository.save(user);
        profileRepository.save(new UserProfile(user, displayNameFor(normalizedEmail)));
    }

    private String displayNameFor(String email) {
        String displayName = email.substring(0, email.indexOf('@'));
        return displayName.length() > 100 ? displayName.substring(0, 100) : displayName;
    }
}
