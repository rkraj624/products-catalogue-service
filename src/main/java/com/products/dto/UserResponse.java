package com.products.dto;

import java.util.UUID;

import com.products.model.Role;
import com.products.model.User;

public record UserResponse(UUID id, String name, String email, Role role) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
	}
}
