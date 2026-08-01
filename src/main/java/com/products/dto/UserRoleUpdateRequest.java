package com.products.dto;

import com.products.model.Role;

import jakarta.validation.constraints.NotNull;

public record UserRoleUpdateRequest(@NotNull Role role) {
}
