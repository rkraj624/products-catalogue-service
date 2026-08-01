package com.products.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.products.service.UserService;

@Configuration
public class InitialAdminConfig {

	@Bean
	ApplicationRunner initialAdmin(
			UserService userService,
			@Value("${app.security.initial-admin.email}") String email,
			@Value("${app.security.initial-admin.password}") String password) {
		return arguments -> userService.createInitialAdmin(email, password);
	}
}
