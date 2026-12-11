package com.supermarket.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReturnItemRequest(
        @NotNull(message = "Sale item ID is required")
        Long saleItemId,

        @NotNull(message = "Return quantity is required")
        @Positive(message = "Return quantity must be greater than 0")
        Integer quantity
) {
}
