package com.stockflow.order_service.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.stockflow.com.inventry.ProductResponse;
import com.stockflow.com.inventry.ReleaseStockResponse;
import com.stockflow.com.inventry.ReserveStockResponse;
import com.stockflow.order_service.client.InventoryGrpcClient;
import com.stockflow.order_service.dto.OrderRequest;
import com.stockflow.order_service.dto.OrderResponse;
import com.stockflow.order_service.dto.ProductDto;
import com.stockflow.order_service.exception.OrderNotFoundException;
import com.stockflow.order_service.exception.OrdersConflictException;
import com.stockflow.order_service.model.Order;
import com.stockflow.order_service.model.OrderStatus;
import com.stockflow.order_service.repository.OrderRepository;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;

@Service
public class OrderService {
 
    private final OrderRepository repository;
    private final InventoryGrpcClient grpcClient;

    public OrderService(OrderRepository repository, InventoryGrpcClient grpcClient){
        this.repository = repository;
        this.grpcClient = grpcClient;
    }

    private void validateRequest(OrderRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                "Order request cannot be null"
            );
        }
        if (request.productId() == null
                || request.productId().isBlank()) {

            throw new IllegalArgumentException(
                "Product ID cannot be empty"
            );
        }
        if (request.quantity() <= 0) {

            throw new IllegalArgumentException(
                "Quantity must be greater than zero"
            );
        }
    }

    private boolean isDefiniteRejection(Status.Code code) {
        return switch (code) {
            case INVALID_ARGUMENT,
                 NOT_FOUND,
                 FAILED_PRECONDITION -> true;

            default -> false;
        };
    }

    public OrderResponse createOrder(OrderRequest request){
        validateRequest(request);
        ProductResponse product = grpcClient.getProduct(request.productId());
        String orderId = UUID.randomUUID().toString();
        long totalPrice = Math.multiplyExact(product.getPriceInPaise(), request.quantity());
        Order order = new Order(orderId, request.productId(), request.quantity());
        order.setTotalPriceInPaise(totalPrice);
        synchronized(order){
            repository.saveorder(order);
            return reserveOrder(order);
        }
    }

    public OrderResponse reserveOrder(Order order){
        try {
            ReserveStockResponse reservation = grpcClient.reserveStock(
                order.getProductId(), order.getQuantity(), order.getOrderId()
            );
            if(!reservation.getReserved()){
                order.setStatus(OrderStatus.FAILED);
            }else if(!reservation.getReservationId().isBlank()){
                order.setReservationId(reservation.getReservationId());
                order.setStatus(OrderStatus.CONFIRMED);
            }
        } catch (StatusRuntimeException e) {
            Status.Code code = e.getStatus().getCode();
            if(isDefiniteRejection(code)){
                order.setStatus(OrderStatus.FAILED);
            }else{
                order.setStatus(OrderStatus.PENDING);
            }
        }
        repository.saveorder(order);
        return OrderResponse.from(order);
    }

    public Order findOrder(String orderId){
        if(orderId == null || orderId.isBlank()){
            throw new IllegalArgumentException(
                "OrderId cannot be empty"
            );
        }
        return repository.getOrderById(orderId).orElseThrow(
            () -> new OrderNotFoundException(
                "Order Not Found: "+orderId
            )
        );
    }

    public OrderResponse retryOrder(String orderId){
        Order order = findOrder(orderId);
        synchronized(order){
            if(order.getStatus()==OrderStatus.CONFIRMED){
                return OrderResponse.from(order);
            }
            if(order.getStatus() == OrderStatus.PENDING){
                throw new OrdersConflictException(
                    "Only Confirmed Orders can be retired"
                );
            }
            return reserveOrder(order);
        }
    }

    public OrderResponse getOrder(String orderId){
        Order order = findOrder(orderId);
        synchronized(order){
            return OrderResponse.from(order);
        }
    }

    public List<OrderResponse> getAllOrders(){
        return repository.findAllOrders()
                    .stream()
                    .map(
                        order -> {
                            synchronized (order){
                                return OrderResponse.from(order);
                            }
                        }
                    ).toList();
    }

    public OrderResponse cancelOrder(String orderId){
        Order order = findOrder(orderId);
        synchronized(order){
            if(order.getStatus() == OrderStatus.CANCELLED){
                return OrderResponse.from(order);
            }
            if(order.getStatus() != OrderStatus.CONFIRMED && 
                order.getStatus() != OrderStatus.CANCELLATION_PENDING){
                    throw new OrdersConflictException(
                        "Order Cannot be cancelled in this state: "+ order.getStatus()
                    );
            }
            order.setStatus(
                OrderStatus.CANCELLATION_PENDING
            );
            repository.saveorder(order);
            try {
                ReleaseStockResponse response = grpcClient.releaseStock(order.getReservationId());
                if(response.getReleased()){
                    order.setStatus(
                        OrderStatus.CANCELLED
                    );
                }
            } catch (StatusRuntimeException e) {
                order.setStatus(
                    OrderStatus.CANCELLATION_PENDING
                );
            }
            repository.saveorder(order);
            return OrderResponse.from(order);
        }
    }

    public ProductDto getProduct(String productId){
        return ProductDto.from(grpcClient.getProduct(productId));
    }

    public List<ProductDto> getAllProduct(){
        return grpcClient.listProducts()
                .stream()
                .map(ProductDto::from)
                .toList();
    }
}
