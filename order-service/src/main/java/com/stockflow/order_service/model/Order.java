package com.stockflow.order_service.model;

import java.time.Instant;

public class Order {
    private final String orderId;
    private final String productId;
    private final int quantity;

    private String reservationId;
    private long totalPriceInPaise;
    private OrderStatus status;

    private final Instant createdAt;
    private Instant updatedAt;

    public Order(String orderId, String productId, int quantity){
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = OrderStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
        this.updatedAt = Instant.now();
    }

    public long getTotalPriceInPaise() {
        return totalPriceInPaise;
    }

    public void setTotalPriceInPaise(long totalPriceInPaise) {
        this.totalPriceInPaise = totalPriceInPaise;
        this.updatedAt = Instant.now();
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
