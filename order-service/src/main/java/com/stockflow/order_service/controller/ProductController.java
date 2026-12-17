package com.stockflow.order_service.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.order_service.dto.ProductDto;
import com.stockflow.order_service.service.OrderService;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;



/**
 * ProductController
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final OrderService service;
    public ProductController(OrderService service){
        this.service = service;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable String productId) {
        return ResponseEntity.ok(
            service.getProduct(productId)
        );
    }

    @GetMapping
    public ResponseEntity<List<ProductDto>> getAllProduct() {
        return ResponseEntity.ok(
            service.getAllProduct()
        );
    }
        

}