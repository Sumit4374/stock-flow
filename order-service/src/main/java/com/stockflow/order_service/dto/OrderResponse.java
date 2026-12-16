package com.stockflow.order_service.dto;

import java.time.Instant;

import com.stockflow.order_service.model.Order;
import com.stockflow.order_service.model.OrderStatus;

/**
 * OrderResponse
 */
public record OrderResponse(
    String orderId,
    String productId,
    int quantity,
    String reservationId,
    long totalPriceInPaise,
    OrderStatus status,
    Instant createdAt,
    Instant updatedAt
){
    public static OrderResponse from(Order order){
        return new OrderResponse(
            order.getOrderId(),
            order.getProductId(),
            order.getQuantity(),
            order.getReservationId(),
            order.getTotalPriceInPaise(),
            order.getStatus(),
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
} 