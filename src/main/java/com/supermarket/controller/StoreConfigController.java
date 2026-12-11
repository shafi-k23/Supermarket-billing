package com.supermarket.controller;

import com.supermarket.dto.StoreConfigResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
public class StoreConfigController {

    private final StoreConfigResponse storeConfig;

    public StoreConfigController(
            @Value("${app.store.name:Supermarket POS}") String storeName,
            @Value("${app.store.address:Counter #1, Local Retail Store}") String storeAddress,
            @Value("${app.store.gstin:29ABCDE1234F1Z5}") String storeGstin) {
        this.storeConfig = new StoreConfigResponse(storeName, storeAddress, storeGstin);
    }

    @GetMapping
    public StoreConfigResponse getConfig() {
        return storeConfig;
    }
}
