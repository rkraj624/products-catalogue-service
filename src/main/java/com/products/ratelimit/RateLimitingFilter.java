package com.products.ratelimit;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RateLimitingFilter extends OncePerRequestFilter {

	private final RateLimitService rateLimitService;

	public RateLimitingFilter(RateLimitService rateLimitService) {
		this.rateLimitService = rateLimitService;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith("/api/") || "OPTIONS".equalsIgnoreCase(request.getMethod());
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String key = clientKey(request);
		RateLimitDecision decision = rateLimitService.check(key);
		response.setHeader("X-RateLimit-Limit", String.valueOf(decision.limit()));
		response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));

		if (!decision.allowed()) {
			long retryAfterSeconds = Math.max(1, decision.retryAfter().toSeconds());
			response.setStatus(429);
			response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
			response.setContentType("application/json");
			response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded\"}");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String clientKey(HttpServletRequest request) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.isAuthenticated()
				&& authentication.getName() != null
				&& !"anonymousUser".equals(authentication.getName())) {
			return "user:" + authentication.getName();
		}
		return "ip:" + request.getRemoteAddr();
	}
}
