package com.supermarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CloseShiftRequest(
        @NotNull(message = "Actual counted cash is required")
        @DecimalMin(value = "0.00", message = "Actual cash cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Actual cash must have at most 2 decimal places")
        BigDecimal actualCash,

        @Size(max = 255, message = "Notes must be at most 255 characters")
        String notes
) {
}
