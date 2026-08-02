package com.products.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SlidingWindowRateLimiter implements RateLimiter {

	private final long limit;
	private final Duration window;
	private final Map<String, Deque<Instant>> requests = new ConcurrentHashMap<>();

	public SlidingWindowRateLimiter(long limit, Duration window) {
		if (limit < 1 || window.isZero() || window.isNegative()) {
			throw new IllegalArgumentException("Limit and window must be positive");
		}
		this.limit = limit;
		this.window = window;
	}

	@Override
	public RateLimitDecision check(String key, Instant now) {
		Deque<Instant> timestamps = requests.computeIfAbsent(key, ignored -> new ArrayDeque<>());
		synchronized (timestamps) {
			Instant cutoff = now.minus(window);
			while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
				timestamps.removeFirst();
			}
			if (timestamps.size() < limit) {
				timestamps.addLast(now);
				return new RateLimitDecision(true, limit, limit - timestamps.size(), Duration.ZERO);
			}
			return new RateLimitDecision(false, limit, 0, Duration.between(now, timestamps.peekFirst().plus(window)));
		}
	}
}
