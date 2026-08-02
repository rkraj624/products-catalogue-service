package com.products.ratelimit;

public enum RateLimitAlgorithm {
	TOKEN_BUCKET,
	FIXED_WINDOW,
	SLIDING_WINDOW,
	LEAKY_BUCKET
}
