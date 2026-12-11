package com.supermarket.service;

import com.supermarket.dto.CreateReturnRequest;
import com.supermarket.dto.ReturnItemRequest;
import com.supermarket.dto.SaleReturnItemResponse;
import com.supermarket.dto.SaleReturnResponse;
import com.supermarket.exception.BadRequestException;
import com.supermarket.exception.ResourceNotFoundException;
import com.supermarket.model.AppUser;
import com.supermarket.model.Product;
import com.supermarket.model.Sale;
import com.supermarket.model.SaleItem;
import com.supermarket.model.SaleReturn;
import com.supermarket.model.SaleReturnItem;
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

@Service
public class ReturnService {

    private static final DateTimeFormatter RETURN_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final SaleReturnRepository saleReturnRepository;
    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final CurrentUserService currentUserService;
    private final ShiftService shiftService;

    public ReturnService(
            SaleReturnRepository saleReturnRepository,
            SaleRepository saleRepository,
            ProductRepository productRepository,
            CurrentUserService currentUserService,
            ShiftService shiftService) {
        this.saleReturnRepository = saleReturnRepository;
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.currentUserService = currentUserService;
        this.shiftService = shiftService;
    }

    public record ReturnCreationResult(SaleReturnResponse saleReturn, boolean created) {
    }

    private record ReturnPlan(
            SaleItem saleItem,
            Product product,
            int quantity,
            BigDecimal unitRefund,
            BigDecimal refundTotal) {
    }

    @Transactional
    public ReturnCreationResult createReturn(CreateReturnRequest request) {
        Optional<SaleReturn> existing = saleReturnRepository.findDetailedByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return new ReturnCreationResult(toResponse(existing.get()), false);
        }

        Sale sale = saleRepository.findDetailedById(request.saleId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with id: " + request.saleId()));

        Map<Long, SaleItem> saleItemById = new HashMap<>();
        for (SaleItem item : sale.getItems()) {
            saleItemById.put(item.getId(), item);
        }

        Map<Long, Integer> qtyBySaleItemId = new LinkedHashMap<>();
        for (ReturnItemRequest reqItem : request.items()) {
            qtyBySaleItemId.merge(reqItem.saleItemId(), reqItem.quantity(), Integer::sum);
        }

        List<Long> productIds = new ArrayList<>();
        for (Long saleItemId : qtyBySaleItemId.keySet()) {
            SaleItem saleItem = saleItemById.get(saleItemId);
            if (saleItem == null) {
                throw new BadRequestException("Sale item " + saleItemId + " does not belong to invoice " + sale.getInvoiceNumber());
            }
            Long productId = saleItem.getProduct().getId();
            if (!productIds.contains(productId)) {
                productIds.add(productId);
            }
        }
        Collections.sort(productIds);

        Map<Long, Product> lockedProducts = new HashMap<>();
        for (Long productId : productIds) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
            lockedProducts.put(productId, product);
        }

        List<ReturnPlan> plans = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : qtyBySaleItemId.entrySet()) {
            SaleItem saleItem = saleItemById.get(entry.getKey());
            int returnQty = entry.getValue();
            int alreadyReturned = saleReturnRepository.sumReturnedQuantityBySaleItemId(saleItem.getId());
            int remainingQty = saleItem.getQuantity() - alreadyReturned;

            if (remainingQty <= 0) {
                throw new BadRequestException(saleItem.getProductName() + " has already been fully returned.");
            }
            if (returnQty > remainingQty) {
                throw new BadRequestException(
                        "Cannot return " + returnQty + " of " + saleItem.getProductName()
                                + " (remaining returnable: " + remainingQty + ")");
            }

            BigDecimal netPaid = saleItem.getTaxableAmount().add(saleItem.getGstAmount()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal alreadyRefunded = saleReturnRepository.sumRefundTotalBySaleItemId(saleItem.getId());
            if (alreadyRefunded == null) {
                alreadyRefunded = ZERO;
            }
            BigDecimal remainingPaid = netPaid.subtract(alreadyRefunded).max(ZERO).setScale(2, RoundingMode.HALF_UP);

            BigDecimal unitRefund = netPaid.divide(BigDecimal.valueOf(saleItem.getQuantity()), 2, RoundingMode.HALF_UP);
            BigDecimal refundTotal;
            if (returnQty == remainingQty) {
                refundTotal = remainingPaid;
            } else {
                refundTotal = unitRefund.multiply(BigDecimal.valueOf(returnQty)).setScale(2, RoundingMode.HALF_UP);
                if (refundTotal.compareTo(remainingPaid) > 0) {
                    refundTotal = remainingPaid;
                }
            }

            Product lockedProduct = lockedProducts.get(saleItem.getProduct().getId());
            plans.add(new ReturnPlan(saleItem, lockedProduct, returnQty, unitRefund, refundTotal));
        }

        LocalDateTime now = LocalDateTime.now();
        Long returnId = saleReturnRepository.nextReturnId();
        String returnNumber = String.format("RET-%s-%04d", now.format(RETURN_DATE_FORMAT), returnId);

        SaleReturn saleReturn = new SaleReturn();
        saleReturn.setId(returnId);
        saleReturn.setReturnNumber(returnNumber);
        saleReturn.setSale(sale);
        saleReturn.setIdempotencyKey(request.idempotencyKey());
        saleReturn.setReason(request.reason() != null && !request.reason().isBlank() ? request.reason().trim() : "Customer Return");
        saleReturn.setCreatedAt(now);

        Optional<AppUser> currentUser = currentUserService.getOptionalCurrentUser();
        if (currentUser.isPresent()) {
            AppUser user = currentUser.get();
            saleReturn.setUser(user);
            Optional<Shift> activeShift = shiftService.findActiveShiftEntity(user.getId());
            if (activeShift.isPresent()) {
                saleReturn.setShift(activeShift.get());
                saleReturn.setCounter(activeShift.get().getCounter());
            }
        }

        BigDecimal totalRefund = ZERO;
        BigDecimal taxableRefund = ZERO;
        BigDecimal cgstRefund = ZERO;
        BigDecimal sgstRefund = ZERO;
        BigDecimal totalTaxRefund = ZERO;

        for (ReturnPlan plan : plans) {
            Product product = plan.product();
            product.setAvailableStock(product.getAvailableStock() + plan.quantity());

            SaleItem saleItem = plan.saleItem();
            BigDecimal gstRate = saleItem.getGstRate() != null
                    ? saleItem.getGstRate().setScale(2, RoundingMode.HALF_UP)
                    : ZERO;

            BigDecimal refundTotal = plan.refundTotal();
            BigDecimal itemTaxable;
            BigDecimal itemGst;
            BigDecimal itemCgst;
            BigDecimal itemSgst;

            if (gstRate.compareTo(BigDecimal.ZERO) == 0 || refundTotal.compareTo(BigDecimal.ZERO) == 0) {
                itemTaxable = refundTotal;
                itemGst = ZERO;
                itemCgst = ZERO;
                itemSgst = ZERO;
            } else {
                itemTaxable = refundTotal.multiply(ONE_HUNDRED)
                        .divide(ONE_HUNDRED.add(gstRate), 2, RoundingMode.HALF_UP);
                itemGst = refundTotal.subtract(itemTaxable).setScale(2, RoundingMode.HALF_UP);
                itemCgst = itemGst.divide(TWO, 2, RoundingMode.HALF_UP);
                itemSgst = itemGst.subtract(itemCgst).setScale(2, RoundingMode.HALF_UP);
            }

            totalRefund = totalRefund.add(refundTotal);
            taxableRefund = taxableRefund.add(itemTaxable);
            cgstRefund = cgstRefund.add(itemCgst);
            sgstRefund = sgstRefund.add(itemSgst);
            totalTaxRefund = totalTaxRefund.add(itemGst);

            SaleReturnItem returnItem = new SaleReturnItem();
            returnItem.setSaleItem(saleItem);
            returnItem.setProduct(product);
            returnItem.setProductName(saleItem.getProductName());
            returnItem.setHsnCode(saleItem.getHsnCode());
            returnItem.setGstRate(gstRate);
            returnItem.setQuantity(plan.quantity());
            returnItem.setUnitRefund(plan.unitRefund());
            returnItem.setRefundTotal(refundTotal);
            returnItem.setTaxableAmount(itemTaxable);
            returnItem.setCgstAmount(itemCgst);
            returnItem.setSgstAmount(itemSgst);
            returnItem.setGstAmount(itemGst);
            saleReturn.addItem(returnItem);
        }

        saleReturn.setTotalRefund(totalRefund.setScale(2, RoundingMode.HALF_UP));
        saleReturn.setTaxableRefund(taxableRefund.setScale(2, RoundingMode.HALF_UP));
        saleReturn.setCgstRefund(cgstRefund.setScale(2, RoundingMode.HALF_UP));
        saleReturn.setSgstRefund(sgstRefund.setScale(2, RoundingMode.HALF_UP));
        saleReturn.setTotalTaxRefund(totalTaxRefund.setScale(2, RoundingMode.HALF_UP));

        productRepository.saveAll(lockedProducts.values());
        SaleReturn saved = saleReturnRepository.save(saleReturn);
        return new ReturnCreationResult(toResponse(saved), true);
    }

    @Transactional(readOnly = true)
    public Optional<SaleReturnResponse> findByIdempotencyKey(UUID idempotencyKey) {
        return saleReturnRepository.findDetailedByIdempotencyKey(idempotencyKey)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<SaleReturnResponse> listReturns(String q) {
        String term = (q == null) ? null : q.trim();
        return saleReturnRepository.searchReturns(term).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SaleReturnResponse getReturn(Long id) {
        SaleReturn saleReturn = saleReturnRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Return not found with id: " + id));
        return toResponse(saleReturn);
    }

    private SaleReturnResponse toResponse(SaleReturn r) {
        List<SaleReturnItemResponse> itemResponses = r.getItems().stream()
                .map(item -> new SaleReturnItemResponse(
                        item.getId(),
                        item.getSaleItem().getId(),
                        item.getProduct().getId(),
                        item.getProductName(),
                        item.getHsnCode(),
                        item.getGstRate(),
                        item.getQuantity(),
                        item.getUnitRefund(),
                        item.getRefundTotal(),
                        item.getTaxableAmount(),
                        item.getCgstAmount(),
                        item.getSgstAmount(),
                        item.getGstAmount()))
                .toList();

        return new SaleReturnResponse(
                r.getId(),
                r.getReturnNumber(),
                r.getSale().getId(),
                r.getSale().getInvoiceNumber(),
                r.getIdempotencyKey(),
                r.getReason(),
                r.getUser() != null ? r.getUser().getFullName() : null,
                r.getCounter() != null ? r.getCounter().getName() : null,
                r.getTotalRefund(),
                r.getTaxableRefund(),
                r.getCgstRefund(),
                r.getSgstRefund(),
                r.getTotalTaxRefund(),
                r.getCreatedAt(),
                itemResponses);
    }
}
