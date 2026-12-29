package com.finpilot.profile.service;

import com.finpilot.auth.entity.UserAccount;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.profile.dto.UpdateProfileRequest;
import com.finpilot.profile.entity.UserProfile;
import com.finpilot.profile.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserProfileServiceTest {

    @Test
    void updatesProfileUsingTheSuppliedUserIdentity() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("member@example.test");
        when(user.isEmailVerified()).thenReturn(true);
        UserProfile profile = new UserProfile(user, "Member");
        UserProfileRepository repository = mock(UserProfileRepository.class);
        when(repository.findById(userId)).thenReturn(Optional.of(profile));

        var response = new UserProfileService(repository).updateProfile(
                userId,
                new UpdateProfileRequest("  Alex  ", "America/New_York", "en-US", false)
        );

        assertEquals("Alex", response.displayName());
        assertEquals("America/New_York", response.timezone());
        assertEquals("en-US", response.locale());
        assertEquals(userId, response.userId());
        assertEquals(false, response.emailNotificationsEnabled());
    }

    @Test
    void rejectsUnknownTimezoneInsteadOfSavingIt() {
        UUID userId = UUID.randomUUID();
        UserProfileRepository repository = mock(UserProfileRepository.class);

        assertThrows(
                InvalidRequestException.class,
                () -> new UserProfileService(repository).updateProfile(
                        userId,
                        new UpdateProfileRequest("Alex", "Not/A_Timezone", "en", true)
                )
        );
    }
}
