package com.products.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import com.products.dto.ApiError;
import com.products.ratelimit.RateLimitingFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			ObjectMapper objectMapper,
			RateLimitingFilter rateLimitingFilter) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.POST, "/api/users").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**").hasAnyRole("USER", "ADMIN")
						.requestMatchers("/api/products/**").hasRole("ADMIN")
						.requestMatchers("/api/users/**").hasRole("ADMIN")
						.anyRequest().denyAll())
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, exception) -> writeError(
								response, objectMapper, HttpStatus.UNAUTHORIZED, "Authentication is required."))
						.accessDeniedHandler((request, response, exception) -> writeError(
								response, objectMapper, HttpStatus.FORBIDDEN, "You do not have permission to perform this action.")))
				.addFilterAfter(rateLimitingFilter, BasicAuthenticationFilter.class)
				.httpBasic(Customizer.withDefaults())
				.build();
	}

	private void writeError(
			jakarta.servlet.http.HttpServletResponse response,
			ObjectMapper objectMapper,
			HttpStatus status,
			String message) throws java.io.IOException {
		response.setStatus(status.value());
		response.setContentType("application/json");
		objectMapper.writeValue(response.getOutputStream(), ApiError.of(status.value(), status.getReasonPhrase(), message));
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}
}
