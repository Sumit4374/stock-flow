package com.stockflow.inventory_service.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import com.stockflow.inventory_service.model.Product;
import com.stockflow.inventory_service.model.Reservation;

import jakarta.annotation.PostConstruct;

@Repository 
public class InventoryRepository {
    
    private Map<String,Product> products = new ConcurrentHashMap<>();
    private Map<String,Reservation> reservations = new ConcurrentHashMap<>();
    private Map<String,String> orderReservation = new ConcurrentHashMap<>();

    @PostConstruct 
    public void initializedInventory(){
        saveProduct(new Product(
                "P101", "Keyboard", 50, 150000
        ));

        saveProduct(new Product(
                "P102", "Mouse", 100, 80000
        ));

        saveProduct(new Product(
                "P103", "Monitor", 20, 1200000
        ));

        saveProduct(new Product(
                "P104", "Headphones", 0, 200000
        ));
    }

    public Product saveProduct(Product product){
        this.products.put(
            product.getProductId(), product);
        return product;
    }
    public Optional<Product> getProductById(String productId){
        return Optional.ofNullable(
            this.products.get(productId)
        );
    }
    public List<Product> findAllProducts(){
        return new ArrayList<>(products.values());
    }
    public boolean existByProductId(String productId){
        return this.products.containsKey(productId);
    }

    public Reservation saveReservation(Reservation reservation){
        this.reservations.put(
            reservation.getReservationId(), reservation);
        this.orderReservation.put(
            reservation.getOrderId(), reservation.getReservationId());
        return reservation;
    }
    public Optional<Reservation> getReservationById(String reservationId){
        return Optional.ofNullable(
            this.reservations.get(reservationId)
        );
    }
    public List<Reservation> findAllReservation(){
        return new ArrayList<>(this.reservations.values());
    }
    public Optional<Reservation> findReservationByOrderId(String orderId){
        String reservationId = this.orderReservation.get(orderId);
        if(reservationId == null){
            return Optional.empty();
        }
        return Optional.ofNullable(
            this.reservations.get(reservationId)
        );
    }

}
