package com.products.ratelimit;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class RateLimitService {

	private final RateLimitProperties properties;
	private final RateLimiter rateLimiter;
	private final Clock clock;

	@Autowired
	public RateLimitService(RateLimitProperties properties) {
		this(properties, Clock.systemUTC());
	}

	RateLimitService(RateLimitProperties properties, Clock clock) {
		this.properties = properties;
		this.clock = clock;
		this.rateLimiter = createRateLimiter(properties);
	}

	public RateLimitDecision check(String key) {
		if (!properties.isEnabled()) {
			return new RateLimitDecision(true, Long.MAX_VALUE, Long.MAX_VALUE, java.time.Duration.ZERO);
		}
		return rateLimiter.check(key, clock.instant());
	}

	private RateLimiter createRateLimiter(RateLimitProperties properties) {
		return switch (properties.getAlgorithm()) {
			case TOKEN_BUCKET -> new TokenBucketRateLimiter(properties.getBurstCapacity(), properties.getWindow());
			case FIXED_WINDOW -> new FixedWindowRateLimiter(properties.getLimit(), properties.getWindow());
			case SLIDING_WINDOW -> new SlidingWindowRateLimiter(properties.getLimit(), properties.getWindow());
			case LEAKY_BUCKET -> new LeakyBucketRateLimiter(properties.getBurstCapacity(), properties.getWindow());
		};
	}
}
