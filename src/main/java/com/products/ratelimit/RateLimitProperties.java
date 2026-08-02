package com.products.ratelimit;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

	private boolean enabled = true;
	private RateLimitAlgorithm algorithm = RateLimitAlgorithm.TOKEN_BUCKET;
	private long limit = 60;
	private long burstCapacity = 20;
	private Duration window = Duration.ofMinutes(1);

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public RateLimitAlgorithm getAlgorithm() {
		return algorithm;
	}

	public void setAlgorithm(RateLimitAlgorithm algorithm) {
		this.algorithm = algorithm;
	}

	public long getLimit() {
		return limit;
	}

	public void setLimit(long limit) {
		this.limit = limit;
	}

	public long getBurstCapacity() {
		return burstCapacity;
	}

	public void setBurstCapacity(long burstCapacity) {
		this.burstCapacity = burstCapacity;
	}

	public Duration getWindow() {
		return window;
	}

	public void setWindow(Duration window) {
		this.window = window;
	}
}
