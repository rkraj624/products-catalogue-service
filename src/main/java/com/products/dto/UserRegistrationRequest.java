package com.products.dto;

import com.products.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegistrationRequest(
		@NotBlank @Size(max = 100) String name,
		@NotBlank @Email @Size(max = 255) String email,
		@NotBlank @Size(min = 4, max = 72, message = "password must be between 4 and 72 characters") String password,
		Role role) {
}
