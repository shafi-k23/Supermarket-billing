package com.supermarket.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SaleResponse(
        Long id,
        String invoiceNumber,
        UUID idempotencyKey,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal totalPayable,
        BigDecimal taxableAmount,
        BigDecimal cgstAmount,
        BigDecimal sgstAmount,
        BigDecimal totalTax,
        BigDecimal totalRefunded,
        String customerName,
        String customerGstin,
        String cashierName,
        String counterName,
        BigDecimal cashReceived,
        BigDecimal changeAmount,
        LocalDateTime createdAt,
        List<SaleItemResponse> items
) {
}
