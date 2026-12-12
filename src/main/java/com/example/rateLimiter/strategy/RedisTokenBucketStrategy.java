package com.example.rateLimiter.strategy;

import java.util.Collections;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import com.example.rateLimiter.model.RateLimitConfig;
import com.example.rateLimiter.model.RateLimitResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

@Component("redisTokenBucket")
public class RedisTokenBucketStrategy implements RateLimiterStrategy {
	
	private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketStrategy.class);

    @Value("${ratelimiter.fail-open:true}")
    private boolean failOpen;
	
	private final StringRedisTemplate redisTemplate;
	private final DefaultRedisScript<List> rateLimitScript;
	
	public RedisTokenBucketStrategy(StringRedisTemplate redisTemplate) {
		this.redisTemplate = redisTemplate;
		
		//Load Lua script in startup
		this.rateLimitScript = new DefaultRedisScript<>();
        this.rateLimitScript.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.rateLimitScript.setResultType(List.class);
	}
	
	@Override
	public RateLimitResult isAllowed(String clientId, RateLimitConfig config) {
		String redisKey = "rate_limit:" + clientId;
		long nowMillis = System.currentTimeMillis();
		
		try {
			List<Long> result = redisTemplate.execute(
					rateLimitScript,
					Collections.singletonList(redisKey),
					String.valueOf(config.getCapacity()),
					String.valueOf(config.getRefillRatePerSecond()),
					String.valueOf(nowMillis)
			);
			
			if (result == null || result.size() < 3) {
                return handleFallback(clientId, config, "Empty response from Redis Lua script");
            }
		
			boolean allowed = result.get(0) == 1L;
			long remainingTokens = result.get(1);
			long retryAfterSeconds = result.get(2);
		
			return new RateLimitResult(allowed, remainingTokens, retryAfterSeconds);
		} catch (Exception ex) {
			return handleFallback(clientId, config, ex.getMessage());
		}
	}
		
		private RateLimitResult handleFallback(String clientId, RateLimitConfig config, String reason) {
	        log.error("Redis rate limiter unavailable for client [{}]. Reason: {}. Fail-Open={}",
	                clientId, reason, failOpen);

	        if (failOpen) {
	            // Availability over strict limiting: allow request through when Redis is down
	            return new RateLimitResult(true, config.getCapacity(), 0);
	        } else {
	            // Security over availability: block request for 5 seconds when Redis is down
	            return new RateLimitResult(false, 0, 5);
	        }
	    }
	
	
}
