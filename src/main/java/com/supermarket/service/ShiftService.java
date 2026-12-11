package com.supermarket.service;

import com.supermarket.dto.CloseShiftRequest;
import com.supermarket.dto.OpenShiftRequest;
import com.supermarket.dto.ShiftResponse;
import com.supermarket.exception.BadRequestException;
import com.supermarket.exception.ConflictException;
import com.supermarket.exception.ResourceNotFoundException;
import com.supermarket.model.AppUser;
import com.supermarket.model.Counter;
import com.supermarket.model.Shift;
import com.supermarket.model.ShiftStatus;
import com.supermarket.model.UserRole;
import com.supermarket.repository.CounterRepository;
import com.supermarket.repository.SaleRepository;
import com.supermarket.repository.SaleReturnRepository;
import com.supermarket.repository.ShiftRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final CounterRepository counterRepository;
    private final SaleRepository saleRepository;
    private final SaleReturnRepository saleReturnRepository;

    public ShiftService(
            ShiftRepository shiftRepository,
            CounterRepository counterRepository,
            SaleRepository saleRepository,
            SaleReturnRepository saleReturnRepository) {
        this.shiftRepository = shiftRepository;
        this.counterRepository = counterRepository;
        this.saleRepository = saleRepository;
        this.saleReturnRepository = saleReturnRepository;
    }

    @Transactional(readOnly = true)
    public Optional<ShiftResponse> getCurrentOpenShift(AppUser user) {
        return shiftRepository.findDetailedByUserIdAndStatus(user.getId(), ShiftStatus.OPEN)
                .map(this::toShiftResponse);
    }

    @Transactional(readOnly = true)
    public Optional<Shift> findActiveShiftEntity(Long userId) {
        return shiftRepository.findDetailedByUserIdAndStatus(userId, ShiftStatus.OPEN);
    }

    @Transactional
    public ShiftResponse openShift(AppUser user, OpenShiftRequest request) {
        if (shiftRepository.findDetailedByUserIdAndStatus(user.getId(), ShiftStatus.OPEN).isPresent()) {
            throw new ConflictException("You already have an open shift. Please close it before opening another.");
        }

        Counter counter = counterRepository.findById(request.counterId())
                .orElseThrow(() -> new ResourceNotFoundException("Counter not found with id: " + request.counterId()));

        if (!Boolean.TRUE.equals(counter.getIsActive())) {
            throw new BadRequestException("Counter is inactive: " + counter.getName());
        }

        Optional<Shift> counterOpenShift = shiftRepository.findDetailedByCounterIdAndStatus(counter.getId(), ShiftStatus.OPEN);
        if (counterOpenShift.isPresent()) {
            throw new ConflictException(
                    counter.getName() + " already has an open shift operated by " + counterOpenShift.get().getUser().getFullName());
        }

        Shift shift = new Shift();
        shift.setUser(user);
        shift.setCounter(counter);
        shift.setStatus(ShiftStatus.OPEN);
        shift.setOpeningCash(request.openingCash().setScale(2, RoundingMode.HALF_UP));
        shift.setOpenedAt(LocalDateTime.now());

        Shift saved = shiftRepository.save(shift);
        return toShiftResponse(saved);
    }

    @Transactional
    public ShiftResponse closeShift(Long shiftId, AppUser actor, CloseShiftRequest request) {
        Shift shift = shiftRepository.findByIdForUpdate(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found with id: " + shiftId));

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new BadRequestException("Shift is already closed");
        }

        boolean isOwner = shift.getUser().getId().equals(actor.getId());
        boolean isAdmin = actor.getRole() == UserRole.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new BadRequestException("Only the shift cashier or an Admin can close this shift");
        }

        BigDecimal cashSales = safeScale(saleRepository.sumTotalPayableByShiftId(shift.getId()));
        BigDecimal cashRefunds = safeScale(saleReturnRepository.sumTotalRefundByShiftId(shift.getId()));
        BigDecimal openingCash = safeScale(shift.getOpeningCash());
        BigDecimal expectedCash = openingCash.add(cashSales).subtract(cashRefunds).setScale(2, RoundingMode.HALF_UP);
        BigDecimal actualCash = request.actualCash().setScale(2, RoundingMode.HALF_UP);
        BigDecimal variance = actualCash.subtract(expectedCash).setScale(2, RoundingMode.HALF_UP);

        shift.setExpectedCash(expectedCash);
        shift.setActualCash(actualCash);
        shift.setCashVariance(variance);
        shift.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);
        shift.setStatus(ShiftStatus.CLOSED);
        shift.setClosedAt(LocalDateTime.now());

        Shift saved = shiftRepository.save(shift);
        return toShiftResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> listShifts(AppUser viewer) {
        List<Shift> shifts = viewer.getRole() == UserRole.ADMIN
                ? shiftRepository.findAllDetailedOrderByOpenedAtDesc()
                : shiftRepository.findDetailedByUserIdOrderByOpenedAtDesc(viewer.getId());

        return shifts.stream()
                .map(this::toShiftResponse)
                .toList();
    }

    private ShiftResponse toShiftResponse(Shift shift) {
        BigDecimal cashSales = safeScale(saleRepository.sumTotalPayableByShiftId(shift.getId()));
        BigDecimal cashRefunds = safeScale(saleReturnRepository.sumTotalRefundByShiftId(shift.getId()));
        long invoiceCount = saleRepository.countByShiftId(shift.getId());
        BigDecimal openingCash = safeScale(shift.getOpeningCash());
        BigDecimal expectedCash = shift.getExpectedCash() != null
                ? safeScale(shift.getExpectedCash())
                : openingCash.add(cashSales).subtract(cashRefunds).setScale(2, RoundingMode.HALF_UP);

        return new ShiftResponse(
                shift.getId(),
                shift.getUser().getId(),
                shift.getUser().getUsername(),
                shift.getUser().getFullName(),
                shift.getCounter().getId(),
                shift.getCounter().getCode(),
                shift.getCounter().getName(),
                shift.getStatus(),
                openingCash,
                cashSales,
                cashRefunds,
                expectedCash,
                shift.getActualCash() != null ? safeScale(shift.getActualCash()) : null,
                shift.getCashVariance() != null ? safeScale(shift.getCashVariance()) : null,
                invoiceCount,
                shift.getNotes(),
                shift.getOpenedAt(),
                shift.getClosedAt());
    }

    private BigDecimal safeScale(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(2, RoundingMode.HALF_UP);
    }
}
