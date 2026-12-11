package com.supermarket.dto;

import java.math.BigDecimal;

public record DashboardResponse(
        BigDecimal todaySales,
        BigDecimal todayReturns,
        BigDecimal todayNetSales,
        BigDecimal todayTax,
        long todayInvoiceCount,
        long todayReturnCount,
        long totalProducts,
        long activeProducts,
        long outOfStockProducts,
        long lowStockProducts
) {
}
