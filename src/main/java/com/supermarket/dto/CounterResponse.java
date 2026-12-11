package com.supermarket.dto;

public record CounterResponse(
        Long id,
        String code,
        String name,
        boolean active
) {
}
