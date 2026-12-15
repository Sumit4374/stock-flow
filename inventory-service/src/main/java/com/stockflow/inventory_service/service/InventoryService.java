package com.stockflow.inventory_service.service;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.stockflow.inventory_service.exceptions.InsufficientStockException;
import com.stockflow.inventory_service.exceptions.ProductNotFoundException;
import com.stockflow.inventory_service.exceptions.ReservationConflictException;
import com.stockflow.inventory_service.exceptions.ReservationNotFoundException;
import com.stockflow.inventory_service.model.Product;
import com.stockflow.inventory_service.model.Reservation;
import com.stockflow.inventory_service.repository.InventoryRepository;

@Service 
public class InventoryService {

    private final InventoryRepository repository;

    public InventoryService(InventoryRepository repository){
        this.repository = repository;
    }

    private void validateId(String id, String fieldName){
        if(id == null || id.isBlank()){
            throw new IllegalArgumentException(
                "%s cannot be empty".formatted(fieldName)
            );
        }
    }
    private void validateQuantity(int quantity){
        if(quantity <= 0){
            throw new IllegalArgumentException(
                "Quantity must be greater than 0"
            );
        }
    }

    public synchronized Product getProduct(String productId){
        validateId(productId, "Product ID");
        Product product = repository.getProductById(productId).orElseThrow( () ->
            new ProductNotFoundException("Product Not Found: "+productId)
        );
        return copyProduct(product);
    }

    public synchronized boolean checkStock(String productId, int quantity){
        validateQuantity(quantity);
        Product product = getProduct(productId);
        return product.getAvailableQuantity() >= quantity;
    }

    public synchronized Reservation reserveStock(String productId, int quantity, String orderId){
        validateId(productId, "Product ID");
        validateId(orderId, "Order ID");
        validateQuantity(quantity);
        Optional<Reservation> existingReservation = repository.findReservationByOrderId(orderId);
        if(existingReservation.isPresent()){
            Reservation existing = existingReservation.get();
            if(!existing.getProductId().equals(productId) ||
                existing.getQuantity() != quantity ||
                existing.isReleased()){

                    throw new ReservationConflictException("Conflicting Reservation for Order ID: "+orderId);
            }
            return copyReservation(existing);
        }
        Product product  = repository.getProductById(productId).orElseThrow(
            () -> new  ProductNotFoundException("Product Not Found: "+productId)
        );
        if (product.getAvailableQuantity() < quantity) {
            throw new InsufficientStockException(
                "Insufficient stock for product " + productId
                    + ". Requested " + quantity
                    + ", available " + product.getAvailableQuantity()
            );
        }
        String reservationId = UUID.randomUUID().toString();
        Reservation reservation = new Reservation(reservationId, orderId, productId, quantity);
        product.setAvailableQuantity(
            product.getAvailableQuantity() - quantity
        );
        repository.saveProduct(product);
        repository.saveReservation(reservation);
        return copyReservation(reservation);
    }

    public synchronized boolean releaseStock(String reservationId){
        validateId(reservationId, "Reservation ID");
        Reservation reservation = repository.getReservationById(reservationId).orElseThrow(
            () -> new ReservationNotFoundException("Reservation not found "+reservationId)
        );
        if(reservation.isReleased()){
            return true;
        }
        Product product = repository.getProductById(reservation.getProductId()).orElseThrow(
            () -> new ProductNotFoundException("Product not found: "+reservation.getProductId())
        );
        product.setAvailableQuantity(
            product.getAvailableQuantity() + reservation.getQuantity()
        );
        reservation.setReleased(true);
        repository.saveProduct(product);
        repository.saveReservation(reservation);
        return true;
    }

    public synchronized List<Product> listProducts(){
        return repository.findAllProducts()
                        .stream()
                        .map(this::copyProduct)
                        .toList();
    }

    private Product copyProduct(Product product){
        return new Product(
            product.getProductId(),
            product.getName(),
            product.getAvailableQuantity(),
            product.getPriceInPaise()
        );
    }

    private Reservation copyReservation(Reservation reservation){
        Reservation copy = new Reservation(reservation.getReservationId(),
            reservation.getOrderId(), 
            reservation.getProductId(), 
            reservation.getQuantity()
        );
        copy.setReleased(reservation.isReleased());
        return copy;
    }
}
