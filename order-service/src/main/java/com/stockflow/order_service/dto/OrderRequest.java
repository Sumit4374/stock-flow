package com.stockflow.order_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * OrderRequest
 */
public record OrderRequest(
    @NotBlank(message = "Product Id cannot be emtpy.")
    String productId,

    @Positive(message = "Quantity must be greater than Zero")
    int quantity
) {
} 

    
