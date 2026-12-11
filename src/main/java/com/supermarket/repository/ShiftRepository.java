package com.supermarket.repository;

import com.supermarket.model.Shift;
import com.supermarket.model.ShiftStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    @Query("""
            SELECT s FROM Shift s
            JOIN FETCH s.user
            JOIN FETCH s.counter
            WHERE s.user.id = :userId AND s.status = :status
            """)
    Optional<Shift> findDetailedByUserIdAndStatus(@Param("userId") Long userId, @Param("status") ShiftStatus status);

    @Query("""
            SELECT s FROM Shift s
            JOIN FETCH s.user
            JOIN FETCH s.counter
            WHERE s.counter.id = :counterId AND s.status = :status
            """)
    Optional<Shift> findDetailedByCounterIdAndStatus(@Param("counterId") Long counterId, @Param("status") ShiftStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Shift s JOIN FETCH s.user JOIN FETCH s.counter WHERE s.id = :id")
    Optional<Shift> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT s FROM Shift s
            JOIN FETCH s.user
            JOIN FETCH s.counter
            ORDER BY s.openedAt DESC, s.id DESC
            """)
    List<Shift> findAllDetailedOrderByOpenedAtDesc();

    @Query("""
            SELECT s FROM Shift s
            JOIN FETCH s.user
            JOIN FETCH s.counter
            WHERE s.user.id = :userId
            ORDER BY s.openedAt DESC, s.id DESC
            """)
    List<Shift> findDetailedByUserIdOrderByOpenedAtDesc(@Param("userId") Long userId);
}
