package com.acme.loanplatform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;

@Component
public class ApiRateLimitFilter extends OncePerRequestFilter {

    private final StringRedisTemplate redisTemplate;
    private final int requestsPerMinute;

    public ApiRateLimitFilter(
            StringRedisTemplate redisTemplate,
            @Value("${app.rate-limit.api-requests-per-minute:120}") int requestsPerMinute
    ) {
        this.redisTemplate = redisTemplate;
        this.requestsPerMinute = requestsPerMinute;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || request.getRequestURI().equals("/actuator/health")
                || request.getRequestURI().equals("/actuator/info");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        long minuteBucket = Instant.now().getEpochSecond() / 60;
        String clientIp = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String key = "rate:api:" + clientIp + ":" + minuteBucket;

        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(65));
            }

            if (count != null && count > requestsPerMinute) {
                response.setStatus(429);
                response.setCharacterEncoding("UTF-8");
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"status\":429,\"error\":\"Too Many Requests\","
                                + "\"message\":\"API request limit exceeded.\"}"
                );
                return;
            }
        } catch (RedisConnectionFailureException exception) {
            // Fail closed: rate limiting must not silently disappear when Redis is unavailable.
            response.setStatus(503);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"status\":503,\"error\":\"Service Unavailable\","
                            + "\"message\":\"Rate-limit service is temporarily unavailable.\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
