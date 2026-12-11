package com.supermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OpenShiftRequest(
        @NotNull(message = "Counter ID is required")
        Long counterId,

        @NotNull(message = "Opening cash is required")
        @DecimalMin(value = "0.00", message = "Opening cash cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Opening cash must have at most 2 decimal places")
        BigDecimal openingCash
) {
}
