package com.supermarket.dto;

public record StoreConfigResponse(
        String storeName,
        String storeAddress,
        String storeGstin
) {
}
