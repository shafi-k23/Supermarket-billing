package com.supermarket.dto;

import com.supermarket.model.UserRole;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        UserRole role,
        boolean active
) {
}
