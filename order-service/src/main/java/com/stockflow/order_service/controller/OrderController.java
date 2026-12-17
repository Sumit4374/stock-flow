package com.stockflow.order_service.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.order_service.dto.OrderRequest;
import com.stockflow.order_service.dto.OrderResponse;
import com.stockflow.order_service.model.OrderStatus;
import com.stockflow.order_service.service.OrderService;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;


/**
 * OrderController
 */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service){
        this.service = service;
    }

    @PostMapping("/create-order")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request){
        OrderResponse response = service.createOrder(request);
        URI location = URI.create(
            "/api/v1/orders"+ response.orderId()
        );
        return switch (response.status()){
            case CONFIRMED -> 
                ResponseEntity.created(location).body(response);
            case PENDING -> 
                ResponseEntity.accepted().location(location).body(response);
            case FAILED -> 
                ResponseEntity.status(HttpStatus.CONFLICT).location(location).body(response);
            default -> 
                ResponseEntity.ok(response);
        };
    }
    
    @GetMapping("/{orderId")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String orderId) {
        return ResponseEntity.ok(
            service.getOrder(orderId)
        );
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrder(){
        return ResponseEntity.ok(
            service.getAllOrders()
        );
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable String orderId) {
        OrderResponse response = service.cancelOrder(orderId);
        if(response.status() == OrderStatus.CANCELLATION_PENDING){
            return ResponseEntity.accepted().body(response);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{orderId}/retry")
    public ResponseEntity<OrderResponse> retryOrder(@PathVariable String orderId) {
       OrderResponse response = service.retryOrder(orderId);
       return switch (response.status()){
            case PENDING -> ResponseEntity.accepted().body(response);
            case FAILED -> ResponseEntity.status(HttpStatus.CONFLICT).body(response);
            default -> ResponseEntity.ok(response);
       };
    }
}