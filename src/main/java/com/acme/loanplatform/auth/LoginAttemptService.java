package com.acme.loanplatform.auth;

import com.acme.loanplatform.common.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

@Service
public class LoginAttemptService {

    private static final String PREFIX = "auth:login-attempts:";

    private final StringRedisTemplate redisTemplate;
    private final int maximumAttempts;
    private final Duration window;

    public LoginAttemptService(
            StringRedisTemplate redisTemplate,
            @Value("${app.rate-limit.login-attempts:5}") int maximumAttempts,
            @Value("${app.rate-limit.login-window:15m}") Duration window
    ) {
        this.redisTemplate = redisTemplate;
        this.maximumAttempts = maximumAttempts;
        this.window = window;
    }

    public void assertAllowed(String clientIp) {
        String attempts = redisTemplate.opsForValue().get(key(clientIp));
        if (attempts != null && Integer.parseInt(attempts) >= maximumAttempts) {
            throw new TooManyRequestsException(
                    "Too many login attempts. Try again after the rate-limit window."
            );
        }
    }

    public void recordFailure(String clientIp) {
        String key = key(clientIp);
        Long attempts = redisTemplate.opsForValue().increment(key);
        if (attempts != null && attempts == 1L) {
            redisTemplate.expire(key, window);
        }
    }

    public void reset(String clientIp) {
        redisTemplate.delete(key(clientIp));
    }

    private String key(String clientIp) {
        return PREFIX + sha256(clientIp == null ? "unknown" : clientIp);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
