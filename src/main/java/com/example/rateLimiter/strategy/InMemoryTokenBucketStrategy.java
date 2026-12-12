package com.example.rateLimiter.strategy;

import com.example.rateLimiter.model.RateLimitConfig;
import com.example.rateLimiter.model.RateLimitResult;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component("inMemoryTokenBucket")
public class InMemoryTokenBucketStrategy implements RateLimiterStrategy {

    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult isAllowed(String clientId, RateLimitConfig config) {
        TokenBucket bucket = buckets.computeIfAbsent(clientId, id -> new TokenBucket(config.getCapacity(), config.getRefillRatePerSecond()));
        return bucket.tryConsume();
    }

    private static class TokenBucket {
        private final long capacity;
        private final double refillRatePerSecond;
        private double availableTokens;
        private long lastRefillTimestampNanos;

        public TokenBucket(long capacity, double refillRatePerSecond) {
            this.capacity = capacity;
            this.refillRatePerSecond = refillRatePerSecond;
            this.availableTokens = capacity;
            this.lastRefillTimestampNanos = System.nanoTime();
        }

        public synchronized RateLimitResult tryConsume() {
            refill();

            if (availableTokens >= 1.0) {
                availableTokens -= 1.0;
                return new RateLimitResult(true, (long) availableTokens, 0);
            }

            double tokensNeeded = 1.0 - availableTokens;
            long retryAfterSeconds = (long) Math.ceil(tokensNeeded / refillRatePerSecond);

            return new RateLimitResult(false, 0, retryAfterSeconds);
        }

        private void refill() {
            long now = System.nanoTime();
            double elapsedSeconds = (now - lastRefillTimestampNanos) / 1_000_000_000.0;

            if (elapsedSeconds > 0) {
                double tokensToAdd = elapsedSeconds * refillRatePerSecond;
                availableTokens = Math.min(capacity, availableTokens + tokensToAdd);
                lastRefillTimestampNanos = now;
            }
        }
    } 
}