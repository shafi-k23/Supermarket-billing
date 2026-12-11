package com.supermarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCounterRequest(
        @NotBlank(message = "Counter code is required")
        @Size(max = 20, message = "Counter code must be at most 20 characters")
        String code,

        @NotBlank(message = "Counter name is required")
        @Size(max = 80, message = "Counter name must be at most 80 characters")
        String name
) {
}
