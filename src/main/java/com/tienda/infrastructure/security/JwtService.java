package com.tienda.infrastructure.security;

import com.tienda.application.AuthenticatedUser;
import com.tienda.domain.model.Role;
import com.tienda.domain.model.User;
import com.tienda.domain.port.TokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService implements TokenProvider {

    private final SecretKey key;
    private final Duration validity;
    private final Clock clock;

    public JwtService(@Value("${store.jwt.secret}") String secret,
                      @Value("${store.jwt.expiration-hours}") long expirationHours,
                      Clock clock) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.validity = Duration.ofHours(expirationHours);
        this.clock = clock;
    }

    @Override
    public String generate(User user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(user.id()))
                .claim("name", user.name())
                .claim("role", user.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(validity)))
                .signWith(key)
                .compact();
    }

    // Lanza JwtException si el token no es válido o venció
    public AuthenticatedUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        try {
            return new AuthenticatedUser(
                    Long.valueOf(claims.getSubject()),
                    claims.get("name", String.class),
                    Role.valueOf(claims.get("role", String.class)));
        } catch (IllegalArgumentException e) {
            throw new JwtException("Token con datos inválidos", e);
        }
    }
}
