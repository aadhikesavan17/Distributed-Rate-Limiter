package com.example.rateLimiter.strategy;

import com.example.rateLimiter.model.RateLimitConfig;
import com.example.rateLimiter.model.RateLimitResult;

public interface RateLimiterStrategy {
	RateLimitResult isAllowed(String clientId, RateLimitConfig config);
}
