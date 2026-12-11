package com.supermarket.controller;

import com.supermarket.dto.CounterResponse;
import com.supermarket.dto.CreateCounterRequest;
import com.supermarket.exception.ConflictException;
import com.supermarket.exception.ResourceNotFoundException;
import com.supermarket.model.Counter;
import com.supermarket.repository.CounterRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/counters")
public class CounterController {

    private final CounterRepository counterRepository;

    public CounterController(CounterRepository counterRepository) {
        this.counterRepository = counterRepository;
    }

    @GetMapping
    public List<CounterResponse> listCounters() {
        return counterRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    public ResponseEntity<CounterResponse> createCounter(@Valid @RequestBody CreateCounterRequest request) {
        String code = request.code().trim().toUpperCase();
        if (counterRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Counter code already exists: " + code);
        }

        Counter counter = new Counter();
        counter.setCode(code);
        counter.setName(request.name().trim());
        counter.setIsActive(true);

        Counter saved = counterRepository.save(counter);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    @PatchMapping("/{id}/toggle")
    public CounterResponse toggleActive(@PathVariable Long id) {
        Counter counter = counterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Counter not found with id: " + id));
        counter.setIsActive(!Boolean.TRUE.equals(counter.getIsActive()));
        return toResponse(counterRepository.save(counter));
    }

    private CounterResponse toResponse(Counter c) {
        return new CounterResponse(c.getId(), c.getCode(), c.getName(), Boolean.TRUE.equals(c.getIsActive()));
    }
}
