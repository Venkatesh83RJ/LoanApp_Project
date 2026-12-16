package com.acme.loanplatform.loan;

import com.acme.loanplatform.loan.dto.LoanResponse;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
public class LoanCacheService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final RedisTemplate<String, LoanResponse> redisTemplate;

    public LoanCacheService(RedisTemplate<String, LoanResponse> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Optional<LoanResponse> get(String key) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
    }

    public void put(String key, LoanResponse response) {
        redisTemplate.opsForValue().set(key, response, CACHE_TTL);
    }

    public void evict(String key) {
        redisTemplate.delete(key);
    }
}
