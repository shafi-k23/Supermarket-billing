package com.supermarket.service;

import com.supermarket.dto.DashboardResponse;
import com.supermarket.repository.ProductRepository;
import com.supermarket.repository.SaleRepository;
import com.supermarket.repository.SaleReturnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class DashboardService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final SaleRepository saleRepository;
    private final SaleReturnRepository saleReturnRepository;
    private final ProductRepository productRepository;

    public DashboardService(
            SaleRepository saleRepository,
            SaleReturnRepository saleReturnRepository,
            ProductRepository productRepository) {
        this.saleRepository = saleRepository;
        this.saleReturnRepository = saleReturnRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboardSummary() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        BigDecimal todaySales = safeScale(saleRepository.sumTotalPayableBetween(startOfDay, endOfDay));
        BigDecimal todayReturns = safeScale(saleReturnRepository.sumTotalRefundBetween(startOfDay, endOfDay));
        BigDecimal todayNetSales = todaySales.subtract(todayReturns).setScale(2, RoundingMode.HALF_UP);
        BigDecimal todayTax = safeScale(saleRepository.sumTotalTaxBetween(startOfDay, endOfDay));

        long todayInvoiceCount = saleRepository.countSalesBetween(startOfDay, endOfDay);
        long todayReturnCount = saleReturnRepository.countReturnsBetween(startOfDay, endOfDay);
        long totalProducts = productRepository.count();
        long activeProducts = productRepository.countByIsActiveTrue();
        long outOfStockProducts = productRepository.countByAvailableStockLessThanEqual(0);
        long lowStockProducts = productRepository.countByAvailableStockBetween(1, LOW_STOCK_THRESHOLD);

        return new DashboardResponse(
                todaySales,
                todayReturns,
                todayNetSales,
                todayTax,
                todayInvoiceCount,
                todayReturnCount,
                totalProducts,
                activeProducts,
                outOfStockProducts,
                lowStockProducts);
    }

    private BigDecimal safeScale(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(2, RoundingMode.HALF_UP);
    }
}
