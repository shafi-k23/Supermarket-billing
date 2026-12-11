package com.supermarket.repository;

import com.supermarket.model.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    @Query(value = "SELECT nextval('sales_id_seq')", nativeQuery = true)
    Long nextSaleId();

    @Query("""
            SELECT DISTINCT s FROM Sale s
            LEFT JOIN FETCH s.items i
            LEFT JOIN FETCH i.product
            LEFT JOIN FETCH s.cashier
            LEFT JOIN FETCH s.counter
            WHERE s.idempotencyKey = :idempotencyKey
            """)
    Optional<Sale> findDetailedByIdempotencyKey(@Param("idempotencyKey") UUID idempotencyKey);

    @Query("""
            SELECT DISTINCT s FROM Sale s
            LEFT JOIN FETCH s.items i
            LEFT JOIN FETCH i.product
            LEFT JOIN FETCH s.cashier
            LEFT JOIN FETCH s.counter
            WHERE s.id = :id
            """)
    Optional<Sale> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT s FROM Sale s
            LEFT JOIN FETCH s.items
            LEFT JOIN FETCH s.cashier
            LEFT JOIN FETCH s.counter
            WHERE (:invoice IS NULL OR :invoice = ''
                OR LOWER(s.invoiceNumber) LIKE LOWER(CONCAT('%', :invoice, '%'))
                OR LOWER(COALESCE(s.customerGstin, '')) LIKE LOWER(CONCAT('%', :invoice, '%'))
                OR LOWER(COALESCE(s.customerName, '')) LIKE LOWER(CONCAT('%', :invoice, '%')))
            ORDER BY s.createdAt DESC, s.id DESC
            """)
    List<Sale> searchSales(@Param("invoice") String invoice);

    @Query("""
            SELECT DISTINCT s FROM Sale s
            LEFT JOIN FETCH s.items
            LEFT JOIN FETCH s.cashier
            LEFT JOIN FETCH s.counter
            WHERE s.createdAt >= :start AND s.createdAt < :end
            ORDER BY s.createdAt ASC, s.id ASC
            """)
    List<Sale> findBetweenDetailed(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COALESCE(SUM(s.totalPayable), 0) FROM Sale s
            WHERE s.createdAt >= :start AND s.createdAt < :end
            """)
    BigDecimal sumTotalPayableBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COALESCE(SUM(s.totalTax), 0) FROM Sale s
            WHERE s.createdAt >= :start AND s.createdAt < :end
            """)
    BigDecimal sumTotalTaxBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COUNT(s) FROM Sale s
            WHERE s.createdAt >= :start AND s.createdAt < :end
            """)
    long countSalesBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COALESCE(SUM(s.totalPayable), 0) FROM Sale s
            WHERE s.shift.id = :shiftId
            """)
    BigDecimal sumTotalPayableByShiftId(@Param("shiftId") Long shiftId);

    @Query("""
            SELECT COUNT(s) FROM Sale s
            WHERE s.shift.id = :shiftId
            """)
    long countByShiftId(@Param("shiftId") Long shiftId);
}
