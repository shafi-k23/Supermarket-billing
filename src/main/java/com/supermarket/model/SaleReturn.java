package com.supermarket.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "sale_returns", schema = "public")
public class SaleReturn implements Persistable<Long> {

    @Id
    private Long id;

    @Column(name = "return_number", nullable = false, unique = true, length = 40)
    private String returnNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counter_id")
    private Counter counter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @Column(length = 255)
    private String reason;

    @Column(name = "total_refund", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalRefund = BigDecimal.ZERO;

    @Column(name = "taxable_refund", nullable = false, precision = 10, scale = 2)
    private BigDecimal taxableRefund = BigDecimal.ZERO;

    @Column(name = "cgst_refund", nullable = false, precision = 10, scale = 2)
    private BigDecimal cgstRefund = BigDecimal.ZERO;

    @Column(name = "sgst_refund", nullable = false, precision = 10, scale = 2)
    private BigDecimal sgstRefund = BigDecimal.ZERO;

    @Column(name = "total_tax_refund", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalTaxRefund = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "saleReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<SaleReturnItem> items = new ArrayList<>();

    @Transient
    private boolean isNew = true;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        this.isNew = false;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReturnNumber() {
        return returnNumber;
    }

    public void setReturnNumber(String returnNumber) {
        this.returnNumber = returnNumber;
    }

    public Sale getSale() {
        return sale;
    }

    public void setSale(Sale sale) {
        this.sale = sale;
    }

    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(UUID idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public Counter getCounter() {
        return counter;
    }

    public void setCounter(Counter counter) {
        this.counter = counter;
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public BigDecimal getTotalRefund() {
        return totalRefund;
    }

    public void setTotalRefund(BigDecimal totalRefund) {
        this.totalRefund = totalRefund;
    }

    public BigDecimal getTaxableRefund() {
        return taxableRefund;
    }

    public void setTaxableRefund(BigDecimal taxableRefund) {
        this.taxableRefund = taxableRefund;
    }

    public BigDecimal getCgstRefund() {
        return cgstRefund;
    }

    public void setCgstRefund(BigDecimal cgstRefund) {
        this.cgstRefund = cgstRefund;
    }

    public BigDecimal getSgstRefund() {
        return sgstRefund;
    }

    public void setSgstRefund(BigDecimal sgstRefund) {
        this.sgstRefund = sgstRefund;
    }

    public BigDecimal getTotalTaxRefund() {
        return totalTaxRefund;
    }

    public void setTotalTaxRefund(BigDecimal totalTaxRefund) {
        this.totalTaxRefund = totalTaxRefund;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<SaleReturnItem> getItems() {
        return items;
    }

    public void addItem(SaleReturnItem item) {
        items.add(item);
        item.setSaleReturn(this);
    }
}
