package com.supermarket.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        long invoiceCount,
        long returnCount,
        BigDecimal grossSales,
        BigDecimal totalDiscount,
        BigDecimal netSales,
        BigDecimal taxableSales,
        BigDecimal cgstTotal,
        BigDecimal sgstTotal,
        BigDecimal totalGst,
        BigDecimal totalRefunds,
        BigDecimal netRevenue,
        BigDecimal averageBillValue,
        List<DailySalesRow> dailyBreakdown,
        List<GstSlabRow> gstSlabBreakdown,
        List<TopProductRow> topProducts,
        List<LowStockRow> lowStockProducts
) {
    public record DailySalesRow(
            LocalDate date,
            long invoiceCount,
            BigDecimal netSales,
            BigDecimal totalGst,
            BigDecimal refunds,
            BigDecimal netRevenue
    ) {
    }

    public record GstSlabRow(
            BigDecimal gstRate,
            BigDecimal taxableAmount,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal totalTax
    ) {
    }

    public record TopProductRow(
            Long productId,
            String productName,
            long unitsSold,
            BigDecimal revenue
    ) {
    }

    public record LowStockRow(
            Long id,
            String name,
            String sku,
            int availableStock,
            String unit
    ) {
    }
}
