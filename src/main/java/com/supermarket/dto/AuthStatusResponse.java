package com.supermarket.dto;

public record AuthStatusResponse(
        boolean authenticated,
        UserResponse user
) {
}
