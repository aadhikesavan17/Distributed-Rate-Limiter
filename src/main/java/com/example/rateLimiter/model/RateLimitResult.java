package com.example.rateLimiter.model;

public class RateLimitResult {
	private boolean allowed;
	private long remainingTokens;
	private long retryAfterSeconds;
	
	
	public RateLimitResult(boolean allowed, long remainingTokens, long retryAfterSeconds) {
		this.allowed = allowed;
		this.remainingTokens = remainingTokens;
		this.retryAfterSeconds = retryAfterSeconds;
	}


	public boolean isAllowed() {
		return allowed;
	}


	public void setAllowed(boolean allowed) {
		this.allowed = allowed;
	}


	public long getRemainingTokens() {
		return remainingTokens;
	}


	public void setRemainingTokens(long remainingTokens) {
		this.remainingTokens = remainingTokens;
	}


	public long getRetryAfterSeconds() {
		return retryAfterSeconds;
	}


	public void setRetryAfterSeconds(long retryAfterSeconds) {
		this.retryAfterSeconds = retryAfterSeconds;
	}
	
	
}
