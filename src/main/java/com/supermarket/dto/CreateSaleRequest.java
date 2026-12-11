package com.supermarket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateSaleRequest(
        @NotNull(message = "Idempotency key is required")
        UUID idempotencyKey,

        @NotEmpty(message = "Cart must contain at least one item")
        @Valid
        List<SaleItemRequest> items,

        @DecimalMin(value = "0.00", message = "Discount cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Discount must have at most 2 decimal places")
        BigDecimal discount,

        @NotNull(message = "Cash received is required")
        @DecimalMin(value = "0.00", message = "Cash received cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Cash received must have at most 2 decimal places")
        BigDecimal cashReceived,

        @Size(max = 120, message = "Customer name must be at most 120 characters")
        String customerName,

        @Size(max = 15, message = "Customer GSTIN must be 15 characters")
        String customerGstin
) {
}
