package com.products.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LeakyBucketRateLimiter implements RateLimiter {

	private final long capacity;
	private final double leakPerSecond;
	private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

	public LeakyBucketRateLimiter(long capacity, Duration leakWindow) {
		if (capacity < 1 || leakWindow.isZero() || leakWindow.isNegative()) {
			throw new IllegalArgumentException("Capacity and leak window must be positive");
		}
		this.capacity = capacity;
		this.leakPerSecond = capacity / (double) leakWindow.toNanos() * 1_000_000_000d;
	}

	@Override
	public RateLimitDecision check(String key, Instant now) {
		Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(0, now));
		synchronized (bucket) {
			long nowNanos = now.getEpochSecond() * 1_000_000_000L + now.getNano();
			long lastNanos = bucket.lastUpdated.getEpochSecond() * 1_000_000_000L + bucket.lastUpdated.getNano();
			long elapsedNanos = Math.max(0, nowNanos - lastNanos);
			bucket.level = Math.max(0, bucket.level - elapsedNanos / 1_000_000_000d * leakPerSecond);
			bucket.lastUpdated = now;

			if (bucket.level < capacity) {
				bucket.level++;
				return new RateLimitDecision(true, capacity, Math.max(0, (long) (capacity - bucket.level)), Duration.ZERO);
			}

			long retryNanos = (long) Math.ceil(1d / leakPerSecond * 1_000_000_000d);
			return new RateLimitDecision(false, capacity, 0, Duration.ofNanos(Math.max(1, retryNanos)));
		}
	}

	private static final class Bucket {
		private double level;
		private Instant lastUpdated;

		private Bucket(double level, Instant lastUpdated) {
			this.level = level;
			this.lastUpdated = lastUpdated;
		}
	}
}
