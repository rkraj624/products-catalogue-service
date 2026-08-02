package com.products.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitingFilterTest {

	@Test
	void rejectedRequestReturns429AndRateLimitHeaders() throws Exception {
		RateLimitProperties properties = new RateLimitProperties();
		properties.setAlgorithm(RateLimitAlgorithm.FIXED_WINDOW);
		properties.setLimit(1);
		properties.setWindow(java.time.Duration.ofMinutes(1));
		RateLimitService service = new RateLimitService(
				properties,
				Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
		RateLimitingFilter filter = new RateLimitingFilter(service);

		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
		request.setRemoteAddr("127.0.0.1");
		MockHttpServletResponse firstResponse = new MockHttpServletResponse();
		filter.doFilter(request, firstResponse, new MockFilterChain());

		MockHttpServletResponse secondResponse = new MockHttpServletResponse();
		filter.doFilter(request, secondResponse, new MockFilterChain());

		assertThat(firstResponse.getStatus()).isEqualTo(200);
		assertThat(secondResponse.getStatus()).isEqualTo(429);
		assertThat(secondResponse.getHeader("X-RateLimit-Limit")).isEqualTo("1");
		assertThat(secondResponse.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
		assertThat(secondResponse.getHeader("Retry-After")).isEqualTo("60");
		assertThat(secondResponse.getContentAsString()).contains("Too Many Requests");
	}
}
