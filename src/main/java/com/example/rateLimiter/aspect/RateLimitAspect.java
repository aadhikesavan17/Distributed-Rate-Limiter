package com.example.rateLimiter.aspect;

import com.example.rateLimiter.annotation.RateLimit;
import com.example.rateLimiter.exception.RateLimitExceededException;
import com.example.rateLimiter.model.RateLimitConfig;
import com.example.rateLimiter.model.RateLimitResult;
import com.example.rateLimiter.strategy.RateLimiterStrategy;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class RateLimitAspect {

    private final RateLimiterStrategy rateLimiterStrategy;

    // Switch between "redisTokenBucket" and "inMemoryTokenBucket" right here!
    public RateLimitAspect(@Qualifier("redisTokenBucket") RateLimiterStrategy rateLimiterStrategy) {
        this.rateLimiterStrategy = rateLimiterStrategy;
    }

    @Around("@annotation(rateLimit)")
    public Object enforceRateLimit(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        HttpServletResponse response = attributes.getResponse();

        // 1. Identify client (API Key header -> fallback to IP address)
        String clientId = extractClientId(request);

        // 2. Build config from @RateLimit annotation values
        RateLimitConfig config = new RateLimitConfig(
                rateLimit.capacity(),
                rateLimit.refillRatePerSecond()
        );

        // 3. Check rate limit using chosen Strategy
        RateLimitResult result = rateLimiterStrategy.isAllowed(clientId, config);

        // 4. Attach standard Rate Limit HTTP headers
        if (response != null) {
            response.setHeader("X-RateLimit-Limit", String.valueOf(rateLimit.capacity()));
            response.setHeader("X-RateLimit-Remaining", String.valueOf(result.getRemainingTokens()));
        }

        // 5. Block if rejected (HTTP 429), otherwise allow controller method to run
        if (!result.isAllowed()) {
            if (response != null) {
                response.setHeader("Retry-After", String.valueOf(result.getRetryAfterSeconds()));
            }
            throw new RateLimitExceededException(
                    "Rate limit exceeded. Try again in " + result.getRetryAfterSeconds() + " seconds.",
                    result.getRetryAfterSeconds()
            );
        }

        return joinPoint.proceed();
    }

    private String extractClientId(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-KEY");
        if (apiKey != null && !apiKey.isBlank()) {
            return "apikey:" + apiKey;
        }
        return "ip:" + request.getRemoteAddr();
    }
}