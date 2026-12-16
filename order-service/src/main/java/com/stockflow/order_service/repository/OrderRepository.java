package com.stockflow.order_service.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import com.stockflow.order_service.model.Order;

/**
 * OrderRepository
 */
@Repository
public class OrderRepository {

    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public Order saveorder(Order order){
        orders.put(order.getOrderId(), order);
        return order;
    }    

    public Optional<Order> getOrderById(String orderId){
        return Optional.ofNullable(
            orders.get(orderId)
        );
    }

    public List<Order> findAllOrders(){
        return new ArrayList<>(orders.values());
    }

    public boolean existbyOrderId(String orderId){
        return orders.containsKey(orderId);
    }

    public long count(){
        return orders.size();
    }
}