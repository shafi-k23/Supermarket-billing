package com.supermarket.dto;

import java.math.BigDecimal;

public record SaleItemResponse(
        Long id,
        Long productId,
        String productName,
        String hsnCode,
        BigDecimal gstRate,
        BigDecimal unitPrice,
        Integer quantity,
        int returnedQuantity,
        BigDecimal lineTotal,
        BigDecimal taxableAmount,
        BigDecimal cgstAmount,
        BigDecimal sgstAmount,
        BigDecimal gstAmount
) {
}
