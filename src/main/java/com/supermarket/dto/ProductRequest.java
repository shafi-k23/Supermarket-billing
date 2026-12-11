package com.supermarket.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name must be at most 150 characters")
        String name,

        @NotBlank(message = "SKU is required")
        @Size(max = 50, message = "SKU must be at most 50 characters")
        String sku,

        @NotBlank(message = "Barcode is required")
        @Size(max = 50, message = "Barcode must be at most 50 characters")
        String barcode,

        @NotNull(message = "Selling price is required")
        @DecimalMin(value = "0.01", message = "Selling price must be greater than 0")
        @Digits(integer = 8, fraction = 2, message = "Selling price must have at most 2 decimal places")
        BigDecimal sellingPrice,

        @PositiveOrZero(message = "Available stock cannot be negative")
        Integer availableStock,

        @NotBlank(message = "Unit is required")
        @Size(max = 20, message = "Unit must be at most 20 characters")
        String unit,

        @Size(max = 15, message = "HSN code must be at most 15 characters")
        String hsnCode,

        @DecimalMin(value = "0.00", message = "GST rate cannot be negative")
        @DecimalMax(value = "28.00", message = "GST rate cannot exceed 28%")
        @Digits(integer = 2, fraction = 2, message = "GST rate must have at most 2 decimal places")
        BigDecimal gstRate,

        Boolean isActive
) {
}
