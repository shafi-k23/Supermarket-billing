package com.supermarket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateReturnRequest(
        @NotNull(message = "Idempotency key is required")
        UUID idempotencyKey,

        @NotNull(message = "Sale ID is required")
        Long saleId,

        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason,

        @NotEmpty(message = "At least one item must be selected for return")
        @Valid
        List<ReturnItemRequest> items
) {
}
