package com.stockflow.order_service.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import com.stockflow.com.inventry.GetProductRequest;
import com.stockflow.com.inventry.ListProductRequest;
import com.stockflow.com.inventry.ProductResponse;
import com.stockflow.com.inventry.ReleaseStockRequest;
import com.stockflow.com.inventry.ReleaseStockResponse;
import com.stockflow.com.inventry.ReserveStockRequest;
import com.stockflow.com.inventry.ReserveStockResponse;
import com.stockflow.com.inventry.StockRequest;
import com.stockflow.com.inventry.StockResponse;
import com.stockflow.com.inventry.InventoryServiceGrpc.InventoryServiceBlockingStub;

import net.devh.boot.grpc.client.inject.GrpcClient;

/**
 * InventoryGrpcclient
*/
@Service
public class InventoryGrpcClient {
    
    @GrpcClient("inventory-service")
    private InventoryServiceBlockingStub stub;

    private static final long DEADLINE_SECONDS = 3;

    private InventoryServiceBlockingStub client(){
        return stub.withDeadlineAfter(
            DEADLINE_SECONDS,
            TimeUnit.SECONDS
        );
    }

    public ProductResponse getProduct(String productId){
        GetProductRequest request = GetProductRequest.newBuilder()
                                    .setProductId(productId)
                                    .build();
        return client().getProduct(request);
    }

    public StockResponse checkStock(String productId, int quantity){
        StockRequest request = StockRequest.newBuilder()
                                .setProductId(productId)
                                .setQuantity(quantity)
                                .build();
        return client().checkStock(request);
    }

    public ReserveStockResponse reserveStock(String productId, int quantity, String orderId){
        ReserveStockRequest request = ReserveStockRequest.newBuilder()
                                        .setProductId(productId)
                                        .setQuantity(quantity)
                                        .setOrderId(orderId)
                                        .build();
        return client().reserveStock(request);
    }

    public ReleaseStockResponse releaseStock(String reservationId){
        ReleaseStockRequest request = ReleaseStockRequest.newBuilder()
                                        .setReservationId(reservationId)
                                        .build();
        return client().releaseStock(request);
    }

    public List<ProductResponse> listProducts(){
        ListProductRequest request = ListProductRequest.newBuilder().build();
        Iterator<ProductResponse> responses = client().listProducts(request);
        List<ProductResponse> products = new ArrayList<>();
        while (responses.hasNext()) {
            products.add(responses.next());
        }
        return products;
    }
}
