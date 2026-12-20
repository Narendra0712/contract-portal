package com.example.portal.service;

import com.example.portal.model.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

/** Issues and verifies HS256-signed JWTs. */
@Service
public class JwtService {

    private static final Logger AUDIT = LoggerFactory.getLogger("portal.audit");
    private static final String ISSUER = "contract-portal";

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(@Value("${portal.jwt.secret:}") String secret,
                      @Value("${portal.jwt.expiry-minutes:60}") long expiryMinutes) {
        if (secret == null || secret.trim().isEmpty()) {
            // No secret configured: use a random one for this run. Safe, but every restart signs users out
            // and several instances behind a load balancer would not accept each other's tokens.
            byte[] random = new byte[48];
            new SecureRandom().nextBytes(random);
            secret = Base64.getEncoder().encodeToString(random);
            AUDIT.warn("JWT_SECRET is not set - using a random secret for this run. Set JWT_SECRET "
                    + "(32+ characters) so logins survive restarts.");
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "portal.jwt.secret (env JWT_SECRET) must be at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.lifetime = Duration.ofMinutes(expiryMinutes);
    }

    public Duration getLifetime() {
        return lifetime;
    }

    public String issue(String loginId, String name, String domain) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(loginId)
                .claim("name", name)
                .claim("domain", domain)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** @return the user when the token is genuine and not expired, otherwise empty */
    public Optional<AuthUser> parse(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        try {
            Claims c = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build()
                    .parseSignedClaims(token).getPayload();
            LocalDateTime iat = LocalDateTime.ofInstant(c.getIssuedAt().toInstant(), ZoneId.systemDefault());
            String name = c.get("name", String.class);
            return Optional.of(new AuthUser(c.getSubject(), name == null ? c.getSubject() : name, iat));
        } catch (JwtException | IllegalArgumentException e) {
            AUDIT.warn("JWT_REJECTED reason={}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
