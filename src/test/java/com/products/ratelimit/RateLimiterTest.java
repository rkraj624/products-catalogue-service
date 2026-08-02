package com.products.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

	private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

	@Test
	void tokenBucketAllowsBurstThenRefills() {
		RateLimiter limiter = new TokenBucketRateLimiter(2, Duration.ofSeconds(2));

		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START).allowed()).isFalse();
		assertThat(limiter.check("client", START.plusSeconds(1)).allowed()).isTrue();
	}

	@Test
	void fixedWindowRejectsAfterLimitAndResets() {
		RateLimiter limiter = new FixedWindowRateLimiter(2, Duration.ofSeconds(10));

		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START.plusSeconds(1)).allowed()).isTrue();
		assertThat(limiter.check("client", START.plusSeconds(2)).allowed()).isFalse();
		assertThat(limiter.check("client", START.plusSeconds(10)).allowed()).isTrue();
	}

	@Test
	void slidingWindowCountsOnlyTheLastWindow() {
		RateLimiter limiter = new SlidingWindowRateLimiter(2, Duration.ofSeconds(10));

		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START.plusSeconds(1)).allowed()).isTrue();
		assertThat(limiter.check("client", START.plusSeconds(5)).allowed()).isFalse();
		assertThat(limiter.check("client", START.plusSeconds(10)).allowed()).isTrue();
	}

	@Test
	void leakyBucketRejectsWhenQueueIsFullThenLeaks() {
		RateLimiter limiter = new LeakyBucketRateLimiter(2, Duration.ofSeconds(2));

		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START).allowed()).isTrue();
		assertThat(limiter.check("client", START).allowed()).isFalse();
		assertThat(limiter.check("client", START.plusSeconds(1)).allowed()).isTrue();
	}

	@Test
	void clientsHaveIndependentLimits() {
		RateLimiter limiter = new FixedWindowRateLimiter(1, Duration.ofMinutes(1));

		assertThat(limiter.check("client-a", START).allowed()).isTrue();
		assertThat(limiter.check("client-a", START).allowed()).isFalse();
		assertThat(limiter.check("client-b", START).allowed()).isTrue();
	}
}
