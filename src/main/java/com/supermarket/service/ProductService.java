package com.supermarket.service;

import com.supermarket.dto.ProductRequest;
import com.supermarket.exception.ConflictException;
import com.supermarket.exception.ResourceNotFoundException;
import com.supermarket.model.Product;
import com.supermarket.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<Product> listProducts(String q, Boolean activeOnly) {
        String term = (q == null) ? null : q.trim();
        return productRepository.searchProducts(term, Boolean.TRUE.equals(activeOnly));
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    @Transactional
    public Product createProduct(ProductRequest request) {
        String name = request.name().trim();
        String sku = request.sku().trim();
        String barcode = request.barcode().trim();
        String unit = request.unit().trim();

        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("SKU already exists: " + sku);
        }
        if (productRepository.existsByBarcodeIgnoreCase(barcode)) {
            throw new ConflictException("Barcode already exists: " + barcode);
        }

        Product product = new Product();
        product.setName(name);
        product.setSku(sku);
        product.setBarcode(barcode);
        product.setSellingPrice(request.sellingPrice().setScale(2, RoundingMode.HALF_UP));
        product.setAvailableStock(request.availableStock() != null ? request.availableStock() : 0);
        product.setUnit(unit);
        product.setHsnCode(normalizeHsn(request.hsnCode()));
        product.setGstRate(normalizeGstRate(request.gstRate()));
        product.setIsActive(request.isActive() != null ? request.isActive() : true);
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(Long id, ProductRequest request) {
        Product product = getProduct(id);

        String name = request.name().trim();
        String sku = request.sku().trim();
        String barcode = request.barcode().trim();
        String unit = request.unit().trim();

        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ConflictException("SKU already exists: " + sku);
        }
        if (productRepository.existsByBarcodeIgnoreCaseAndIdNot(barcode, id)) {
            throw new ConflictException("Barcode already exists: " + barcode);
        }

        product.setName(name);
        product.setSku(sku);
        product.setBarcode(barcode);
        product.setSellingPrice(request.sellingPrice().setScale(2, RoundingMode.HALF_UP));
        if (request.availableStock() != null) {
            product.setAvailableStock(request.availableStock());
        }
        product.setUnit(unit);
        product.setHsnCode(normalizeHsn(request.hsnCode()));
        if (request.gstRate() != null) {
            product.setGstRate(normalizeGstRate(request.gstRate()));
        }
        if (request.isActive() != null) {
            product.setIsActive(request.isActive());
        }
        return productRepository.save(product);
    }

    private String normalizeHsn(String hsnCode) {
        if (hsnCode == null || hsnCode.isBlank()) {
            return null;
        }
        return hsnCode.trim().toUpperCase();
    }

    private BigDecimal normalizeGstRate(BigDecimal gstRate) {
        if (gstRate == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return gstRate.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public Product addStock(Long id, int quantityToAdd) {
        Product product = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setAvailableStock(product.getAvailableStock() + quantityToAdd);
        return productRepository.save(product);
    }
}
