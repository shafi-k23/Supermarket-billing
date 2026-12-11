package com.supermarket.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleSummaryResponse(
        Long id,
        String invoiceNumber,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal totalPayable,
        BigDecimal totalTax,
        BigDecimal totalRefunded,
        String customerName,
        String customerGstin,
        String cashierName,
        String counterName,
        BigDecimal cashReceived,
        BigDecimal changeAmount,
        int itemCount,
        int totalUnits,
        LocalDateTime createdAt
) {
}
