package com.supermarket.controller;

import com.supermarket.dto.CloseShiftRequest;
import com.supermarket.dto.OpenShiftRequest;
import com.supermarket.dto.ShiftResponse;
import com.supermarket.model.AppUser;
import com.supermarket.security.CurrentUserService;
import com.supermarket.service.ShiftService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final ShiftService shiftService;
    private final CurrentUserService currentUserService;

    public ShiftController(ShiftService shiftService, CurrentUserService currentUserService) {
        this.shiftService = shiftService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/current")
    public ResponseEntity<?> getCurrentShift() {
        AppUser user = currentUserService.requireCurrentUser();
        return shiftService.getCurrentOpenShift(user)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.ok(Map.of("active", false)));
    }

    @PostMapping("/open")
    public ResponseEntity<ShiftResponse> openShift(@Valid @RequestBody OpenShiftRequest request) {
        AppUser user = currentUserService.requireCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.openShift(user, request));
    }

    @PostMapping("/{id}/close")
    public ShiftResponse closeShift(@PathVariable Long id, @Valid @RequestBody CloseShiftRequest request) {
        AppUser user = currentUserService.requireCurrentUser();
        return shiftService.closeShift(id, user, request);
    }

    @GetMapping
    public List<ShiftResponse> listShifts() {
        AppUser user = currentUserService.requireCurrentUser();
        return shiftService.listShifts(user);
    }
}
