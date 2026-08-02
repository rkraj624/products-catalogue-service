package com.products.ratelimit;

import java.time.Instant;

public interface RateLimiter {

	RateLimitDecision check(String key, Instant now);
}
