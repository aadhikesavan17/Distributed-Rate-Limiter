package com.example.rateLimiter.model;

public class RateLimitConfig {
	
	private long capacity;
	private double refillRatePerSecond;
	
	public RateLimitConfig(long capacity, double refillRatePerSecond) {
		this.capacity= capacity;
		this.refillRatePerSecond = refillRatePerSecond;
	}
	

	public long getCapacity() {
		return capacity;
	}

	public void setCapacity(long capacity) {
		this.capacity = capacity;
	}

	public double getRefillRatePerSecond() {
		return refillRatePerSecond;
	}

	public void setRefillRatePerSecond(double refillRatePerSecond) {
		this.refillRatePerSecond = refillRatePerSecond;
	}
	
	
}
