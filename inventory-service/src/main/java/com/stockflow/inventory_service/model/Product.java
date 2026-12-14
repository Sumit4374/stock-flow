package com.stockflow.inventory_service.model;

public class Product {
    
    private String productId;
    private String name;
    private int availableQuantity;
    private long priceInPaise;

    public Product(){}
    public Product(String productId, String name, int availableQuantity, long priceInPaise){
        this.productId = productId;
        this.name = name;
        this.availableQuantity = availableQuantity;
        this.priceInPaise = priceInPaise;
    }
    
    public String getProductId() {
        return productId;
    }
    public void setProductId(String productId) {
        this.productId = productId;
    }
    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }
    public int getAvailableQuantity() {
        return availableQuantity;
    }
    public void setAvailableQuantity(int availableQuantity) {
        this.availableQuantity = availableQuantity;
    }
    public long getPriceInPaise() {
        return priceInPaise;
    }
    public void setPriceInPaise(long priceInPaise) {
        this.priceInPaise = priceInPaise;
    }    
}
