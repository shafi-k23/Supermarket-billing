package com.supermarket.dto;

import com.supermarket.model.ShiftStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ShiftResponse(
        Long id,
        Long userId,
        String username,
        String cashierName,
        Long counterId,
        String counterCode,
        String counterName,
        ShiftStatus status,
        BigDecimal openingCash,
        BigDecimal cashSalesTotal,
        BigDecimal cashRefundsTotal,
        BigDecimal expectedCash,
        BigDecimal actualCash,
        BigDecimal cashVariance,
        long invoiceCount,
        String notes,
        LocalDateTime openedAt,
        LocalDateTime closedAt
) {
}
