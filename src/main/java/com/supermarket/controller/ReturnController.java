package com.supermarket.controller;

import com.supermarket.dto.CreateReturnRequest;
import com.supermarket.dto.SaleReturnResponse;
import com.supermarket.service.ReturnService;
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
@RequestMapping("/api/returns")
public class ReturnController {

    private final ReturnService returnService;

    public ReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    @PostMapping
    public ResponseEntity<SaleReturnResponse> createReturn(@Valid @RequestBody CreateReturnRequest request) {
        try {
            ReturnService.ReturnCreationResult result = returnService.createReturn(request);
            HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
            return ResponseEntity.status(status).body(result.saleReturn());
        } catch (DataIntegrityViolationException ex) {
            Optional<SaleReturnResponse> existing = returnService.findByIdempotencyKey(request.idempotencyKey());
            if (existing.isPresent()) {
                return ResponseEntity.ok(existing.get());
            }
            throw ex;
        }
    }

    @GetMapping
    public List<SaleReturnResponse> listReturns(@RequestParam(required = false) String q) {
        return returnService.listReturns(q);
    }

    @GetMapping("/{id}")
    public SaleReturnResponse getReturn(@PathVariable Long id) {
        return returnService.getReturn(id);
    }
}
