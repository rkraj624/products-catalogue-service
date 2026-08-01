package com.products.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.products.dto.UserRegistrationRequest;
import com.products.model.Role;
import com.products.model.User;
import com.products.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@AfterEach
	void clearAuthentication() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void publicRegistrationCannotCreateAdmin() {
		when(passwordEncoder.encode("1234")).thenReturn("encoded-password");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		UserService userService = new UserService(userRepository, passwordEncoder);

		User result = userService.register(new UserRegistrationRequest(
				"Public User", "public@example.com", "1234", Role.ADMIN));

		assertThat(result.getRole()).isEqualTo(Role.USER);
		assertThat(result.getPassword()).isEqualTo("encoded-password");
	}

	@Test
	void adminCanCreateAdmin() {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(
						"admin@example.com", "password", java.util.List.of(() -> "ROLE_ADMIN")));
		when(passwordEncoder.encode("1234")).thenReturn("encoded-password");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		UserService userService = new UserService(userRepository, passwordEncoder);

		User result = userService.register(new UserRegistrationRequest(
				"New Admin", "new-admin@example.com", "1234", Role.ADMIN));

		assertThat(result.getRole()).isEqualTo(Role.ADMIN);
	}
}
