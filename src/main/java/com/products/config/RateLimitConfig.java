package com.products.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import com.products.ratelimit.RateLimitProperties;
import com.products.ratelimit.RateLimitService;
import com.products.ratelimit.RateLimitingFilter;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitConfig {

	@Bean
	RateLimitingFilter rateLimitingFilter(RateLimitService rateLimitService) {
		return new RateLimitingFilter(rateLimitService);
	}

	@Bean
	FilterRegistrationBean<RateLimitingFilter> rateLimitingFilterRegistration(RateLimitingFilter filter) {
		FilterRegistrationBean<RateLimitingFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setEnabled(false);
		return registration;
	}

}
