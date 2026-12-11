package com.supermarket.dto;

import java.math.BigDecimal;

public record SaleReturnItemResponse(
        Long id,
        Long saleItemId,
        Long productId,
        String productName,
        String hsnCode,
        BigDecimal gstRate,
        Integer quantity,
        BigDecimal unitRefund,
        BigDecimal refundTotal,
        BigDecimal taxableAmount,
        BigDecimal cgstAmount,
        BigDecimal sgstAmount,
        BigDecimal gstAmount
) {
}
