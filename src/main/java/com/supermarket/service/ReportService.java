package com.supermarket.service;

import com.supermarket.dto.ReportResponse;
import com.supermarket.exception.BadRequestException;
import com.supermarket.model.Product;
import com.supermarket.model.Sale;
import com.supermarket.model.SaleItem;
import com.supermarket.model.SaleReturn;
import com.supermarket.model.SaleReturnItem;
import com.supermarket.repository.ProductRepository;
import com.supermarket.repository.SaleRepository;
import com.supermarket.repository.SaleReturnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ReportService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SaleRepository saleRepository;
    private final SaleReturnRepository saleReturnRepository;
    private final ProductRepository productRepository;

    public ReportService(
            SaleRepository saleRepository,
            SaleReturnRepository saleReturnRepository,
            ProductRepository productRepository) {
        this.saleRepository = saleRepository;
        this.saleReturnRepository = saleReturnRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public ReportResponse getReportSummary(LocalDate from, LocalDate to) {
        LocalDate endDate = (to != null) ? to : LocalDate.now();
        LocalDate startDate = (from != null) ? from : endDate.minusDays(6);
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("'from' date cannot be after 'to' date");
        }

        LocalDateTime startTs = startDate.atStartOfDay();
        LocalDateTime endTs = endDate.plusDays(1).atStartOfDay();

        List<Sale> sales = saleRepository.findBetweenDetailed(startTs, endTs);
        List<SaleReturn> returns = saleReturnRepository.findBetween(startTs, endTs);

        BigDecimal grossSales = ZERO;
        BigDecimal totalDiscount = ZERO;
        BigDecimal netSales = ZERO;
        BigDecimal taxableSales = ZERO;
        BigDecimal cgstTotal = ZERO;
        BigDecimal sgstTotal = ZERO;
        BigDecimal totalGst = ZERO;

        Map<LocalDate, DailyAccumulator> dailyMap = new TreeMap<>();
        Map<BigDecimal, GstAccumulator> slabMap = new TreeMap<>();
        Map<Long, ProductAccumulator> productMap = new LinkedHashMap<>();

        for (Sale s : sales) {
            grossSales = grossSales.add(s.getSubtotal());
            totalDiscount = totalDiscount.add(s.getDiscount());
            netSales = netSales.add(s.getTotalPayable());
            taxableSales = taxableSales.add(s.getTaxableAmount());
            cgstTotal = cgstTotal.add(s.getCgstAmount());
            sgstTotal = sgstTotal.add(s.getSgstAmount());
            totalGst = totalGst.add(s.getTotalTax());

            LocalDate day = s.getCreatedAt().toLocalDate();
            DailyAccumulator daily = dailyMap.computeIfAbsent(day, k -> new DailyAccumulator());
            daily.invoiceCount++;
            daily.netSales = daily.netSales.add(s.getTotalPayable());
            daily.totalGst = daily.totalGst.add(s.getTotalTax());

            for (SaleItem item : s.getItems()) {
                BigDecimal rate = item.getGstRate().setScale(2, RoundingMode.HALF_UP);
                GstAccumulator slab = slabMap.computeIfAbsent(rate, k -> new GstAccumulator());
                slab.taxable = slab.taxable.add(item.getTaxableAmount());
                slab.cgst = slab.cgst.add(item.getCgstAmount());
                slab.sgst = slab.sgst.add(item.getSgstAmount());
                slab.total = slab.total.add(item.getGstAmount());

                Long pid = item.getProduct().getId();
                ProductAccumulator pAcc = productMap.computeIfAbsent(pid, k -> new ProductAccumulator(item.getProductName()));
                pAcc.unitsSold += item.getQuantity();
                BigDecimal itemNetRevenue = item.getTaxableAmount().add(item.getGstAmount());
                pAcc.revenue = pAcc.revenue.add(itemNetRevenue);
            }
        }

        BigDecimal totalRefunds = ZERO;
        for (SaleReturn r : returns) {
            totalRefunds = totalRefunds.add(r.getTotalRefund());
            taxableSales = taxableSales.subtract(r.getTaxableRefund());
            cgstTotal = cgstTotal.subtract(r.getCgstRefund());
            sgstTotal = sgstTotal.subtract(r.getSgstRefund());
            totalGst = totalGst.subtract(r.getTotalTaxRefund());

            LocalDate day = r.getCreatedAt().toLocalDate();
            DailyAccumulator daily = dailyMap.computeIfAbsent(day, k -> new DailyAccumulator());
            daily.refunds = daily.refunds.add(r.getTotalRefund());
            daily.totalGst = daily.totalGst.subtract(r.getTotalTaxRefund());

            for (SaleReturnItem ri : r.getItems()) {
                BigDecimal rate = ri.getGstRate().setScale(2, RoundingMode.HALF_UP);
                GstAccumulator slab = slabMap.computeIfAbsent(rate, k -> new GstAccumulator());
                slab.taxable = slab.taxable.subtract(ri.getTaxableAmount());
                slab.cgst = slab.cgst.subtract(ri.getCgstAmount());
                slab.sgst = slab.sgst.subtract(ri.getSgstAmount());
                slab.total = slab.total.subtract(ri.getGstAmount());

                Long pid = ri.getProduct().getId();
                ProductAccumulator pAcc = productMap.computeIfAbsent(pid, k -> new ProductAccumulator(ri.getProductName()));
                pAcc.unitsSold -= ri.getQuantity();
                pAcc.revenue = pAcc.revenue.subtract(ri.getRefundTotal());
            }
        }

        BigDecimal netRevenue = netSales.subtract(totalRefunds).setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgBillValue = sales.isEmpty()
                ? ZERO
                : netSales.divide(BigDecimal.valueOf(sales.size()), 2, RoundingMode.HALF_UP);

        List<ReportResponse.DailySalesRow> dailyRows = dailyMap.entrySet().stream()
                .map(e -> {
                    DailyAccumulator d = e.getValue();
                    return new ReportResponse.DailySalesRow(
                            e.getKey(),
                            d.invoiceCount,
                            d.netSales.setScale(2, RoundingMode.HALF_UP),
                            d.totalGst.setScale(2, RoundingMode.HALF_UP),
                            d.refunds.setScale(2, RoundingMode.HALF_UP),
                            d.netSales.subtract(d.refunds).setScale(2, RoundingMode.HALF_UP));
                })
                .toList();

        List<ReportResponse.GstSlabRow> slabRows = slabMap.entrySet().stream()
                .map(e -> {
                    GstAccumulator g = e.getValue();
                    return new ReportResponse.GstSlabRow(
                            e.getKey(),
                            g.taxable.setScale(2, RoundingMode.HALF_UP),
                            g.cgst.setScale(2, RoundingMode.HALF_UP),
                            g.sgst.setScale(2, RoundingMode.HALF_UP),
                            g.total.setScale(2, RoundingMode.HALF_UP));
                })
                .toList();

        List<ReportResponse.TopProductRow> topProducts = productMap.entrySet().stream()
                .map(e -> new ReportResponse.TopProductRow(
                        e.getKey(),
                        e.getValue().productName,
                        e.getValue().unitsSold,
                        e.getValue().revenue.setScale(2, RoundingMode.HALF_UP)))
                .sorted(Comparator.comparing(ReportResponse.TopProductRow::revenue).reversed()
                        .thenComparing(ReportResponse.TopProductRow::unitsSold, Comparator.reverseOrder()))
                .limit(10)
                .toList();

        List<ReportResponse.LowStockRow> lowStockRows = productRepository.searchProducts(null, false).stream()
                .filter(p -> p.getAvailableStock() <= 5)
                .sorted(Comparator.comparingInt(Product::getAvailableStock).thenComparing(Product::getName))
                .map(p -> new ReportResponse.LowStockRow(p.getId(), p.getName(), p.getSku(), p.getAvailableStock(), p.getUnit()))
                .toList();

        return new ReportResponse(
                startDate,
                endDate,
                sales.size(),
                returns.size(),
                grossSales.setScale(2, RoundingMode.HALF_UP),
                totalDiscount.setScale(2, RoundingMode.HALF_UP),
                netSales.setScale(2, RoundingMode.HALF_UP),
                taxableSales.setScale(2, RoundingMode.HALF_UP),
                cgstTotal.setScale(2, RoundingMode.HALF_UP),
                sgstTotal.setScale(2, RoundingMode.HALF_UP),
                totalGst.setScale(2, RoundingMode.HALF_UP),
                totalRefunds.setScale(2, RoundingMode.HALF_UP),
                netRevenue,
                avgBillValue,
                dailyRows,
                slabRows,
                topProducts,
                lowStockRows);
    }

    @Transactional(readOnly = true)
    public String generateSalesCsv(LocalDate from, LocalDate to) {
        LocalDate endDate = (to != null) ? to : LocalDate.now();
        LocalDate startDate = (from != null) ? from : endDate.minusDays(6);
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("'from' date cannot be after 'to' date");
        }

        List<Sale> sales = saleRepository.findBetweenDetailed(startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay());
        StringBuilder sb = new StringBuilder();
        sb.append("Invoice Number,Date Time,Counter,Cashier,Customer Name,Customer GSTIN,Subtotal,Discount,Taxable Amount,CGST,SGST,Total GST,Total Payable,Cash Received,Change Amount\n");
        for (Sale s : sales) {
            sb.append(csv(s.getInvoiceNumber())).append(',')
                    .append(csv(s.getCreatedAt().format(TS_FMT))).append(',')
                    .append(csv(s.getCounter() != null ? s.getCounter().getName() : "Counter #1")).append(',')
                    .append(csv(s.getCashier() != null ? s.getCashier().getFullName() : "-")).append(',')
                    .append(csv(s.getCustomerName() != null ? s.getCustomerName() : "Walk-in")).append(',')
                    .append(csv(s.getCustomerGstin() != null ? s.getCustomerGstin() : "")).append(',')
                    .append(s.getSubtotal()).append(',')
                    .append(s.getDiscount()).append(',')
                    .append(s.getTaxableAmount()).append(',')
                    .append(s.getCgstAmount()).append(',')
                    .append(s.getSgstAmount()).append(',')
                    .append(s.getTotalTax()).append(',')
                    .append(s.getTotalPayable()).append(',')
                    .append(s.getCashReceived()).append(',')
                    .append(s.getChangeAmount()).append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String generateGstCsv(LocalDate from, LocalDate to) {
        ReportResponse summary = getReportSummary(from, to);
        StringBuilder sb = new StringBuilder();
        sb.append("GST Rate (%),Taxable Amount,CGST Amount,SGST Amount,Total GST\n");
        for (ReportResponse.GstSlabRow row : summary.gstSlabBreakdown()) {
            sb.append(row.gstRate()).append(',')
                    .append(row.taxableAmount()).append(',')
                    .append(row.cgstAmount()).append(',')
                    .append(row.sgstAmount()).append(',')
                    .append(row.totalTax()).append('\n');
        }
        sb.append("TOTAL,")
                .append(summary.taxableSales()).append(',')
                .append(summary.cgstTotal()).append(',')
                .append(summary.sgstTotal()).append(',')
                .append(summary.totalGst()).append('\n');
        return sb.toString();
    }

    private String csv(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static final class DailyAccumulator {
        long invoiceCount = 0;
        BigDecimal netSales = ZERO;
        BigDecimal totalGst = ZERO;
        BigDecimal refunds = ZERO;
    }

    private static final class GstAccumulator {
        BigDecimal taxable = ZERO;
        BigDecimal cgst = ZERO;
        BigDecimal sgst = ZERO;
        BigDecimal total = ZERO;
    }

    private static final class ProductAccumulator {
        final String productName;
        long unitsSold = 0;
        BigDecimal revenue = ZERO;

        ProductAccumulator(String productName) {
            this.productName = productName;
        }
    }
}
