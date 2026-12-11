package com.supermarket.service;

import com.supermarket.dto.CreateSaleRequest;
import com.supermarket.dto.SaleItemRequest;
import com.supermarket.dto.SaleItemResponse;
import com.supermarket.dto.SaleResponse;
import com.supermarket.dto.SaleSummaryResponse;
import com.supermarket.exception.BadRequestException;
import com.supermarket.exception.ResourceNotFoundException;
import com.supermarket.model.AppUser;
import com.supermarket.model.Product;
import com.supermarket.model.Sale;
import com.supermarket.model.SaleItem;
import com.supermarket.model.Shift;
import com.supermarket.repository.ProductRepository;
import com.supermarket.repository.SaleRepository;
import com.supermarket.repository.SaleReturnRepository;
import com.supermarket.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class SaleService {

    private static final DateTimeFormatter INVOICE_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final Pattern GSTIN_PATTERN =
            Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$");

    private final SaleRepository saleRepository;
    private final SaleReturnRepository saleReturnRepository;
    private final ProductRepository productRepository;
    private final CurrentUserService currentUserService;
    private final ShiftService shiftService;

    public SaleService(
            SaleRepository saleRepository,
            SaleReturnRepository saleReturnRepository,
            ProductRepository productRepository,
            CurrentUserService currentUserService,
            ShiftService shiftService) {
        this.saleRepository = saleRepository;
        this.saleReturnRepository = saleReturnRepository;
        this.productRepository = productRepository;
        this.currentUserService = currentUserService;
        this.shiftService = shiftService;
    }

    public record SaleCreationResult(SaleResponse sale, boolean created) {
    }

    private record LinePlan(Product product, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    @Transactional
    public SaleCreationResult createSale(CreateSaleRequest request) {
        Optional<Sale> existing = saleRepository.findDetailedByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return new SaleCreationResult(toSaleResponse(existing.get()), false);
        }

        String customerName = normalizeCustomerName(request.customerName());
        String customerGstin = normalizeAndValidateGstin(request.customerGstin());

        Map<Long, Integer> qtyByProductId = new LinkedHashMap<>();
        for (SaleItemRequest itemReq : request.items()) {
            qtyByProductId.merge(itemReq.productId(), itemReq.quantity(), Integer::sum);
        }

        List<Long> sortedProductIds = new ArrayList<>(qtyByProductId.keySet());
        Collections.sort(sortedProductIds);

        Map<Long, Product> lockedProducts = new HashMap<>();
        for (Long productId : sortedProductIds) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
            lockedProducts.put(productId, product);
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal subtotal = ZERO;
        List<LinePlan> linePlans = new ArrayList<>(qtyByProductId.size());

        // Validate all items and compute gross subtotal before mutating any entity state
        for (Map.Entry<Long, Integer> entry : qtyByProductId.entrySet()) {
            Product product = lockedProducts.get(entry.getKey());
            int requestedQty = entry.getValue();

            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new BadRequestException("Product is inactive and cannot be billed: " + product.getName());
            }
            if (product.getAvailableStock() < requestedQty) {
                throw new BadRequestException(
                        "Insufficient stock for " + product.getName()
                                + " (available: " + product.getAvailableStock()
                                + ", requested: " + requestedQty + ")");
            }

            BigDecimal unitPrice = product.getSellingPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(requestedQty))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            linePlans.add(new LinePlan(product, requestedQty, unitPrice, lineTotal));
        }

        BigDecimal discount = request.discount() != null
                ? request.discount().setScale(2, RoundingMode.HALF_UP)
                : ZERO;

        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Discount cannot be negative");
        }
        if (discount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount (" + discount + ") cannot exceed subtotal (" + subtotal + ")");
        }

        BigDecimal totalPayable = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal cashReceived = request.cashReceived().setScale(2, RoundingMode.HALF_UP);

        if (cashReceived.compareTo(totalPayable) < 0) {
            throw new BadRequestException(
                    "Cash received (" + cashReceived + ") must be at least total payable (" + totalPayable + ")");
        }

        BigDecimal changeAmount = cashReceived.subtract(totalPayable).setScale(2, RoundingMode.HALF_UP);
        BigDecimal[] lineDiscounts = allocateLineDiscounts(linePlans, subtotal, discount);

        Long saleId = saleRepository.nextSaleId();
        String invoiceNumber = String.format("INV-%s-%04d", now.format(INVOICE_DATE_FORMAT), saleId);

        Sale sale = new Sale();
        sale.setId(saleId);
        sale.setInvoiceNumber(invoiceNumber);
        sale.setIdempotencyKey(request.idempotencyKey());
        sale.setSubtotal(subtotal);
        sale.setDiscount(discount);
        sale.setTotalPayable(totalPayable);
        sale.setCustomerName(customerName);
        sale.setCustomerGstin(customerGstin);
        sale.setCashReceived(cashReceived);
        sale.setChangeAmount(changeAmount);
        sale.setCreatedAt(now);

        Optional<AppUser> currentUser = currentUserService.getOptionalCurrentUser();
        if (currentUser.isPresent()) {
            AppUser cashier = currentUser.get();
            sale.setCashier(cashier);
            Optional<Shift> activeShift = shiftService.findActiveShiftEntity(cashier.getId());
            if (activeShift.isPresent()) {
                sale.setShift(activeShift.get());
                sale.setCounter(activeShift.get().getCounter());
            }
        }

        BigDecimal totalTaxable = ZERO;
        BigDecimal totalCgst = ZERO;
        BigDecimal totalSgst = ZERO;
        BigDecimal totalTax = ZERO;

        for (int i = 0; i < linePlans.size(); i++) {
            LinePlan plan = linePlans.get(i);
            Product product = plan.product();
            product.setAvailableStock(product.getAvailableStock() - plan.quantity());

            BigDecimal gstRate = product.getGstRate() != null
                    ? product.getGstRate().setScale(2, RoundingMode.HALF_UP)
                    : ZERO;

            BigDecimal netLineAmount = plan.lineTotal().subtract(lineDiscounts[i]).setScale(2, RoundingMode.HALF_UP);
            BigDecimal taxableAmount;
            BigDecimal gstAmount;
            BigDecimal cgstAmount;
            BigDecimal sgstAmount;

            if (gstRate.compareTo(BigDecimal.ZERO) == 0 || netLineAmount.compareTo(BigDecimal.ZERO) == 0) {
                taxableAmount = netLineAmount;
                gstAmount = ZERO;
                cgstAmount = ZERO;
                sgstAmount = ZERO;
            } else {
                taxableAmount = netLineAmount.multiply(ONE_HUNDRED)
                        .divide(ONE_HUNDRED.add(gstRate), 2, RoundingMode.HALF_UP);
                gstAmount = netLineAmount.subtract(taxableAmount).setScale(2, RoundingMode.HALF_UP);
                cgstAmount = gstAmount.divide(TWO, 2, RoundingMode.HALF_UP);
                sgstAmount = gstAmount.subtract(cgstAmount).setScale(2, RoundingMode.HALF_UP);
            }

            totalTaxable = totalTaxable.add(taxableAmount);
            totalCgst = totalCgst.add(cgstAmount);
            totalSgst = totalSgst.add(sgstAmount);
            totalTax = totalTax.add(gstAmount);

            SaleItem saleItem = new SaleItem();
            saleItem.setProduct(product);
            saleItem.setProductName(product.getName());
            saleItem.setHsnCode(product.getHsnCode());
            saleItem.setGstRate(gstRate);
            saleItem.setUnitPrice(plan.unitPrice());
            saleItem.setQuantity(plan.quantity());
            saleItem.setLineTotal(plan.lineTotal());
            saleItem.setTaxableAmount(taxableAmount);
            saleItem.setCgstAmount(cgstAmount);
            saleItem.setSgstAmount(sgstAmount);
            saleItem.setGstAmount(gstAmount);
            sale.addItem(saleItem);
        }

        sale.setTaxableAmount(totalTaxable.setScale(2, RoundingMode.HALF_UP));
        sale.setCgstAmount(totalCgst.setScale(2, RoundingMode.HALF_UP));
        sale.setSgstAmount(totalSgst.setScale(2, RoundingMode.HALF_UP));
        sale.setTotalTax(totalTax.setScale(2, RoundingMode.HALF_UP));

        productRepository.saveAll(lockedProducts.values());
        Sale savedSale = saleRepository.save(sale);
        return new SaleCreationResult(toSaleResponse(savedSale), true);
    }

    private BigDecimal[] allocateLineDiscounts(List<LinePlan> plans, BigDecimal subtotal, BigDecimal discount) {
        int n = plans.size();
        BigDecimal[] result = new BigDecimal[n];
        if (discount.compareTo(BigDecimal.ZERO) == 0 || subtotal.compareTo(BigDecimal.ZERO) == 0) {
            for (int i = 0; i < n; i++) {
                result[i] = ZERO;
            }
            return result;
        }
        if (discount.compareTo(subtotal) == 0) {
            for (int i = 0; i < n; i++) {
                result[i] = plans.get(i).lineTotal();
            }
            return result;
        }

        int largestIdx = 0;
        for (int i = 1; i < n; i++) {
            if (plans.get(i).lineTotal().compareTo(plans.get(largestIdx).lineTotal()) > 0) {
                largestIdx = i;
            }
        }

        BigDecimal remaining = discount;
        for (int i = 0; i < n; i++) {
            if (i == largestIdx) {
                continue;
            }
            BigDecimal lineTotal = plans.get(i).lineTotal();
            BigDecimal share = discount.multiply(lineTotal).divide(subtotal, 2, RoundingMode.HALF_UP);
            if (share.compareTo(lineTotal) > 0) {
                share = lineTotal;
            }
            if (share.compareTo(remaining) > 0) {
                share = remaining;
            }
            result[i] = share;
            remaining = remaining.subtract(share);
        }
        result[largestIdx] = remaining;
        return result;
    }

    private String normalizeCustomerName(String customerName) {
        if (customerName == null || customerName.isBlank()) {
            return null;
        }
        return customerName.trim();
    }

    private String normalizeAndValidateGstin(String customerGstin) {
        if (customerGstin == null || customerGstin.isBlank()) {
            return null;
        }
        String normalized = customerGstin.trim().toUpperCase();
        if (!GSTIN_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException(
                    "Invalid Customer GSTIN format (expected 15-character GSTIN, e.g. 29ABCDE1234F1Z5)");
        }
        return normalized;
    }

    @Transactional(readOnly = true)
    public Optional<SaleResponse> findByIdempotencyKey(UUID idempotencyKey) {
        return saleRepository.findDetailedByIdempotencyKey(idempotencyKey)
                .map(this::toSaleResponse);
    }

    @Transactional(readOnly = true)
    public List<SaleSummaryResponse> listSales(String invoice) {
        String term = (invoice == null) ? null : invoice.trim();
        Map<Long, BigDecimal> refundsBySaleId = new HashMap<>();
        for (Object[] row : saleReturnRepository.sumTotalRefundBySale()) {
            refundsBySaleId.put((Long) row[0], ((BigDecimal) row[1]).setScale(2, RoundingMode.HALF_UP));
        }
        return saleRepository.searchSales(term).stream()
                .map(s -> toSaleSummaryResponse(s, refundsBySaleId.getOrDefault(s.getId(), ZERO)))
                .toList();
    }

    @Transactional(readOnly = true)
    public SaleResponse getSale(Long id) {
        Sale sale = saleRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + id));
        return toSaleResponse(sale);
    }

    private SaleResponse toSaleResponse(Sale sale) {
        Map<Long, Integer> returnedByItem = new HashMap<>();
        for (Object[] row : saleReturnRepository.sumReturnedQuantitiesBySaleId(sale.getId())) {
            returnedByItem.put((Long) row[0], ((Number) row[1]).intValue());
        }

        BigDecimal totalRefunded = ZERO;
        List<SaleItemResponse> itemResponses = new ArrayList<>();
        for (SaleItem item : sale.getItems()) {
            int returnedQty = returnedByItem.getOrDefault(item.getId(), 0);
            itemResponses.add(new SaleItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProductName(),
                    item.getHsnCode(),
                    item.getGstRate(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    returnedQty,
                    item.getLineTotal(),
                    item.getTaxableAmount(),
                    item.getCgstAmount(),
                    item.getSgstAmount(),
                    item.getGstAmount()));
        }

        for (Object[] row : saleReturnRepository.sumTotalRefundBySale()) {
            if (sale.getId().equals(row[0])) {
                totalRefunded = ((BigDecimal) row[1]).setScale(2, RoundingMode.HALF_UP);
                break;
            }
        }

        return new SaleResponse(
                sale.getId(),
                sale.getInvoiceNumber(),
                sale.getIdempotencyKey(),
                sale.getSubtotal(),
                sale.getDiscount(),
                sale.getTotalPayable(),
                sale.getTaxableAmount(),
                sale.getCgstAmount(),
                sale.getSgstAmount(),
                sale.getTotalTax(),
                totalRefunded,
                sale.getCustomerName(),
                sale.getCustomerGstin(),
                sale.getCashier() != null ? sale.getCashier().getFullName() : null,
                sale.getCounter() != null ? sale.getCounter().getName() : null,
                sale.getCashReceived(),
                sale.getChangeAmount(),
                sale.getCreatedAt(),
                itemResponses);
    }

    private SaleSummaryResponse toSaleSummaryResponse(Sale sale, BigDecimal totalRefunded) {
        int itemCount = sale.getItems().size();
        int totalUnits = sale.getItems().stream()
                .mapToInt(SaleItem::getQuantity)
                .sum();

        return new SaleSummaryResponse(
                sale.getId(),
                sale.getInvoiceNumber(),
                sale.getSubtotal(),
                sale.getDiscount(),
                sale.getTotalPayable(),
                sale.getTotalTax(),
                totalRefunded,
                sale.getCustomerName(),
                sale.getCustomerGstin(),
                sale.getCashier() != null ? sale.getCashier().getFullName() : null,
                sale.getCounter() != null ? sale.getCounter().getName() : null,
                sale.getCashReceived(),
                sale.getChangeAmount(),
                itemCount,
                totalUnits,
                sale.getCreatedAt());
    }
}
