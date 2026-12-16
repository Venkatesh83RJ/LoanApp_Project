package com.acme.loanplatform.security;

import com.acme.loanplatform.user.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private static final String REVOKED_TOKEN_PREFIX = "auth:revoked:";

    private final SecretKey signingKey;
    private final Duration accessTokenTtl;
    private final StringRedisTemplate redisTemplate;

    public JwtService(
            @Value("${app.security.jwt.secret-base64}") String secretBase64,
            @Value("${app.security.jwt.access-token-ttl}") Duration accessTokenTtl,
            StringRedisTemplate redisTemplate
    ) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException("JWT_SECRET_BASE64 must be configured.");
        }

        byte[] keyBytes = Decoders.BASE64.decode(secretBase64);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT signing key must contain at least 256 bits.");
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessTokenTtl = accessTokenTtl;
        this.redisTemplate = redisTemplate;
    }

    public String createAccessToken(AppUser user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .id(UUID.randomUUID().toString())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isRevoked(Claims claims) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(REVOKED_TOKEN_PREFIX + claims.getId()));
    }

    public void revoke(String token) {
        Claims claims = parseClaims(token);
        long secondsRemaining = Duration.between(
                Instant.now(), claims.getExpiration().toInstant()
        ).getSeconds();

        if (secondsRemaining > 0) {
            redisTemplate.opsForValue().set(
                    REVOKED_TOKEN_PREFIX + claims.getId(),
                    "1",
                    Duration.ofSeconds(secondsRemaining)
            );
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }
}
