package com.products.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TokenBucketRateLimiter implements RateLimiter {

	private final long capacity;
	private final double refillTokensPerSecond;
	private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

	public TokenBucketRateLimiter(long capacity, Duration refillWindow) {
		if (capacity < 1 || refillWindow.isZero() || refillWindow.isNegative()) {
			throw new IllegalArgumentException("Capacity and refill window must be positive");
		}
		this.capacity = capacity;
		this.refillTokensPerSecond = capacity / (double) refillWindow.toNanos() * 1_000_000_000d;
	}

	@Override
	public RateLimitDecision check(String key, Instant now) {
		Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity, now));
		synchronized (bucket) {
			long nowNanos = now.getEpochSecond() * 1_000_000_000L + now.getNano();
			long lastNanos = bucket.lastRefill.getEpochSecond() * 1_000_000_000L + bucket.lastRefill.getNano();
			long elapsedNanos = Math.max(0, nowNanos - lastNanos);
			bucket.tokens = Math.min(capacity, bucket.tokens + elapsedNanos / 1_000_000_000d * refillTokensPerSecond);
			bucket.lastRefill = now;

			if (bucket.tokens >= 1d) {
				bucket.tokens -= 1d;
				return new RateLimitDecision(true, capacity, (long) bucket.tokens, Duration.ZERO);
			}

			long retryNanos = (long) Math.ceil((1d - bucket.tokens) / refillTokensPerSecond * 1_000_000_000d);
			return new RateLimitDecision(false, capacity, 0, Duration.ofNanos(Math.max(1, retryNanos)));
		}
	}

	private static final class Bucket {
		private double tokens;
		private Instant lastRefill;

		private Bucket(double tokens, Instant lastRefill) {
			this.tokens = tokens;
			this.lastRefill = lastRefill;
		}
	}
}
