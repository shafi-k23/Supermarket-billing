package com.supermarket.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SaleReturnResponse(
        Long id,
        String returnNumber,
        Long saleId,
        String invoiceNumber,
        UUID idempotencyKey,
        String reason,
        String cashierName,
        String counterName,
        BigDecimal totalRefund,
        BigDecimal taxableRefund,
        BigDecimal cgstRefund,
        BigDecimal sgstRefund,
        BigDecimal totalTaxRefund,
        LocalDateTime createdAt,
        List<SaleReturnItemResponse> items
) {
}
