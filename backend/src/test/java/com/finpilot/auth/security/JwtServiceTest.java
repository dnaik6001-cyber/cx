package com.finpilot.auth.security;

import com.finpilot.auth.config.AuthProperties;
import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(new AuthProperties(
            "0123456789abcdef0123456789abcdef",
            900,
            2_592_000,
            false,
            "Strict",
            "http://localhost:5173",
            5,
            15
    ));

    @Test
    void signedAccessTokenPreservesTheTokenIdentityAndRoles() {
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("local@example.test");
        when(user.getRoles()).thenReturn(Set.of(new Role("ADMIN"), new Role("USER")));

        String token = jwtService.issueAccessToken(user);

        assertEquals(
                new AccessTokenPrincipal(userId, "local@example.test", List.of("ADMIN", "USER")),
                jwtService.parseAccessToken(token)
        );
    }

    @Test
    void rejectsTamperedAccessToken() {
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getEmail()).thenReturn("local@example.test");
        when(user.getRoles()).thenReturn(Set.of(new Role("USER")));
        String token = jwtService.issueAccessToken(user);

        assertThrows(JwtException.class, () -> jwtService.parseAccessToken(token + "tampered"));
    }
}
