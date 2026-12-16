package com.stockflow.order_service.dto;

import com.stockflow.com.inventry.ProductResponse;

/**
 * ProductDto
 */
public record ProductDto(
    String productId,
    String name,
    int availableQuantity,
    long priceInpaise
) {
    public static ProductDto from(ProductResponse product){
        return new ProductDto(
            product.getProductId(),
            product.getName(),
            product.getAvailableQuantity(),
            product.getPriceInPaise()
        );
    }
}