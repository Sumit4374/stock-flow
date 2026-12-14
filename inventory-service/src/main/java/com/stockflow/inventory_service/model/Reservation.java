package com.stockflow.inventory_service.model;

public class Reservation {
    private String reservationId;
    private String orderId;
    private String productId;
    private final int quantity;
    private boolean released;
    public Reservation(String reservationId, String orderId, String productId, int quantity) {
        this.reservationId = reservationId;
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
    }
    public String getReservationId() {
        return reservationId;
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
    public boolean isReleased() {
        return released;
    }
    public void setReleased(boolean released){
        this.released = released;
    }
}
