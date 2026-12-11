package com.supermarket.repository;

import com.supermarket.model.SaleReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SaleReturnRepository extends JpaRepository<SaleReturn, Long> {

    @Query(value = "SELECT nextval('sale_returns_id_seq')", nativeQuery = true)
    Long nextReturnId();

    @Query("""
            SELECT DISTINCT r FROM SaleReturn r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.product
            LEFT JOIN FETCH r.sale
            LEFT JOIN FETCH r.user
            LEFT JOIN FETCH r.counter
            WHERE r.idempotencyKey = :idempotencyKey
            """)
    Optional<SaleReturn> findDetailedByIdempotencyKey(@Param("idempotencyKey") UUID idempotencyKey);

    @Query("""
            SELECT DISTINCT r FROM SaleReturn r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.product
            LEFT JOIN FETCH r.sale
            LEFT JOIN FETCH r.user
            LEFT JOIN FETCH r.counter
            WHERE r.id = :id
            """)
    Optional<SaleReturn> findDetailedById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT r FROM SaleReturn r
            LEFT JOIN FETCH r.items
            LEFT JOIN FETCH r.sale s
            LEFT JOIN FETCH r.user
            LEFT JOIN FETCH r.counter
            WHERE (:q IS NULL OR :q = ''
                OR LOWER(r.returnNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(s.invoiceNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(r.reason, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY r.createdAt DESC, r.id DESC
            """)
    List<SaleReturn> searchReturns(@Param("q") String q);

    @Query("""
            SELECT COALESCE(SUM(ri.quantity), 0) FROM SaleReturnItem ri
            WHERE ri.saleItem.id = :saleItemId
            """)
    int sumReturnedQuantityBySaleItemId(@Param("saleItemId") Long saleItemId);

    @Query("""
            SELECT COALESCE(SUM(ri.refundTotal), 0) FROM SaleReturnItem ri
            WHERE ri.saleItem.id = :saleItemId
            """)
    BigDecimal sumRefundTotalBySaleItemId(@Param("saleItemId") Long saleItemId);

    @Query("""
            SELECT ri.saleItem.id, COALESCE(SUM(ri.quantity), 0)
            FROM SaleReturnItem ri
            WHERE ri.saleReturn.sale.id = :saleId
            GROUP BY ri.saleItem.id
            """)
    List<Object[]> sumReturnedQuantitiesBySaleId(@Param("saleId") Long saleId);

    @Query("""
            SELECT r.sale.id, COALESCE(SUM(r.totalRefund), 0)
            FROM SaleReturn r
            GROUP BY r.sale.id
            """)
    List<Object[]> sumTotalRefundBySale();

    @Query("""
            SELECT COALESCE(SUM(r.totalRefund), 0) FROM SaleReturn r
            WHERE r.shift.id = :shiftId
            """)
    BigDecimal sumTotalRefundByShiftId(@Param("shiftId") Long shiftId);

    @Query("""
            SELECT COALESCE(SUM(r.totalRefund), 0) FROM SaleReturn r
            WHERE r.createdAt >= :start AND r.createdAt < :end
            """)
    BigDecimal sumTotalRefundBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COUNT(r) FROM SaleReturn r
            WHERE r.createdAt >= :start AND r.createdAt < :end
            """)
    long countReturnsBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT DISTINCT r FROM SaleReturn r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.product
            WHERE r.createdAt >= :start AND r.createdAt < :end
            ORDER BY r.createdAt ASC, r.id ASC
            """)
    List<SaleReturn> findBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
