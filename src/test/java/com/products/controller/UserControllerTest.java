package com.products.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.products.config.SecurityConfig;
import com.products.dto.UserRegistrationRequest;
import com.products.dto.UserRoleUpdateRequest;
import com.products.dto.UserUpdateRequest;
import com.products.exception.GlobalExceptionHandler;
import com.products.model.Role;
import com.products.model.User;
import com.products.ratelimit.RateLimitService;
import com.products.service.UserService;

@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, com.products.config.RateLimitConfig.class, RateLimitService.class, GlobalExceptionHandler.class, UserControllerTest.TestSecurityConfiguration.class })
class UserControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserService userService;

	@Test
	void publicUserRegistrationReturnsCreatedUser() throws Exception {
		when(userService.register(any(UserRegistrationRequest.class))).thenReturn(user("new@example.com", Role.USER));

		mockMvc.perform(post("/api/users")
				.contentType("application/json")
				.content("{\"name\":\"New User\",\"email\":\"new@example.com\",\"password\":\"1234\",\"role\":\"USER\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("new@example.com"))
				.andExpect(jsonPath("$.role").value("USER"));

		verify(userService).register(any(UserRegistrationRequest.class));
	}

	@Test
	void shortPasswordReturnsFieldError() throws Exception {
		mockMvc.perform(post("/api/users")
				.contentType("application/json")
				.content("{\"name\":\"New User\",\"email\":\"new@example.com\",\"password\":\"123\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.password").value("password must be between 4 and 72 characters"));

		verify(userService, never()).register(any(UserRegistrationRequest.class));
	}

	@Test
	void regularUserCannotListUsers() throws Exception {
		mockMvc.perform(get("/api/users")
				.with(httpBasic("user@example.com", "userpass")))
				.andExpect(status().isForbidden());

		verify(userService, never()).findAll();
	}

	@Test
	void adminCanListUsers() throws Exception {
		when(userService.findAll()).thenReturn(List.of(user("new@example.com", Role.USER)));

		mockMvc.perform(get("/api/users")
				.with(httpBasic("admin@example.com", "adminpass")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].role").value("USER"));
	}

	@Test
	void adminCanUpdateUserRole() throws Exception {
		UUID userId = UUID.randomUUID();
		when(userService.updateRole(any(UUID.class), any(UserRoleUpdateRequest.class)))
				.thenReturn(java.util.Optional.of(user(userId, "new@example.com", Role.ADMIN)));

		mockMvc.perform(patch("/api/users/{id}/role", userId)
				.with(httpBasic("admin@example.com", "adminpass"))
				.contentType("application/json")
				.content("{\"role\":\"ADMIN\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("ADMIN"));

		verify(userService).updateRole(any(UUID.class), any(UserRoleUpdateRequest.class));
	}

	private static User user(String email, Role role) {
		return user(UUID.randomUUID(), email, role);
	}

	private static User user(UUID id, String email, Role role) {
		User user = new User();
		try {
			var idField = User.class.getDeclaredField("id");
			idField.setAccessible(true);
			idField.set(user, id);
		} catch (ReflectiveOperationException exception) {
			throw new AssertionError(exception);
		}
		user.setName("Test User");
		user.setEmail(email);
		user.setRole(role);
		return user;
	}

	@TestConfiguration
	static class TestSecurityConfiguration {

		@Bean
		UserDetailsService userDetailsService() {
			return new InMemoryUserDetailsManager(
					org.springframework.security.core.userdetails.User.withUsername("user@example.com").password("{noop}userpass").roles("USER").build(),
					org.springframework.security.core.userdetails.User.withUsername("admin@example.com").password("{noop}adminpass").roles("ADMIN").build());
		}
	}
}
