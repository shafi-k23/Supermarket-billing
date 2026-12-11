package com.supermarket.controller;

import com.supermarket.dto.CreateSaleRequest;
import com.supermarket.dto.SaleResponse;
import com.supermarket.dto.SaleSummaryResponse;
import com.supermarket.service.SaleService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @PostMapping
    public ResponseEntity<SaleResponse> createSale(@Valid @RequestBody CreateSaleRequest request) {
        try {
            SaleService.SaleCreationResult result = saleService.createSale(request);
            HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
            return ResponseEntity.status(status).body(result.sale());
        } catch (DataIntegrityViolationException ex) {
            Optional<SaleResponse> existing = saleService.findByIdempotencyKey(request.idempotencyKey());
            if (existing.isPresent()) {
                return ResponseEntity.ok(existing.get());
            }
            throw ex;
        }
    }

    @GetMapping
    public List<SaleSummaryResponse> listSales(@RequestParam(required = false) String invoice) {
        return saleService.listSales(invoice);
    }

    @GetMapping("/{id}")
    public SaleResponse getSale(@PathVariable Long id) {
        return saleService.getSale(id);
    }
}
