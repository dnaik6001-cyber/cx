package com.finpilot.auth.security;

import com.finpilot.auth.config.AuthProperties;
import com.finpilot.auth.entity.Role;
import com.finpilot.auth.entity.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final AuthProperties properties;
    private final SecretKey signingKey;

    public JwtService(AuthProperties properties) {
        this.properties = properties;
        this.signingKey = Keys.hmacShaKeyFor(properties.jwtSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String issueAccessToken(UserAccount user) {
        Instant now = Instant.now();
        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.accessTokenTtlSeconds())))
                .signWith(signingKey)
                .compact();
    }

    public AccessTokenPrincipal parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String email = claims.get("email", String.class);
        Object rawRoles = claims.get("roles");
        if (email == null || !(rawRoles instanceof List<?> roleValues)) {
            throw new MalformedJwtException("Required access-token claims are missing");
        }

        List<String> roles = new ArrayList<>(roleValues.size());
        for (Object role : roleValues) {
            if (!(role instanceof String roleName)) {
                throw new MalformedJwtException("Access-token role claim is invalid");
            }
            roles.add(roleName);
        }

        return new AccessTokenPrincipal(
                UUID.fromString(claims.getSubject()),
                email,
                List.copyOf(roles)
        );
    }
}
