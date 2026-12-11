package com.supermarket.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockAddRequest(
        @NotNull(message = "Quantity to add is required")
        @Positive(message = "Quantity to add must be greater than 0")
        Integer quantity
) {
}
