package com.products.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FixedWindowRateLimiter implements RateLimiter {

	private final long limit;
	private final Duration window;
	private final Map<String, Window> windows = new ConcurrentHashMap<>();

	public FixedWindowRateLimiter(long limit, Duration window) {
		if (limit < 1 || window.isZero() || window.isNegative()) {
			throw new IllegalArgumentException("Limit and window must be positive");
		}
		this.limit = limit;
		this.window = window;
	}

	@Override
	public RateLimitDecision check(String key, Instant now) {
		Window current = windows.computeIfAbsent(key, ignored -> new Window(now, 0));
		synchronized (current) {
			if (!now.isBefore(current.startedAt.plus(window))) {
				current.startedAt = now;
				current.count = 0;
			}
			if (current.count < limit) {
				current.count++;
				return new RateLimitDecision(true, limit, limit - current.count, Duration.ZERO);
			}
			return new RateLimitDecision(false, limit, 0, Duration.between(now, current.startedAt.plus(window)));
		}
	}

	private static final class Window {
		private Instant startedAt;
		private long count;

		private Window(Instant startedAt, long count) {
			this.startedAt = startedAt;
			this.count = count;
		}
	}
}
