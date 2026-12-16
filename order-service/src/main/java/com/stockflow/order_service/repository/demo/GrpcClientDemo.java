package com.stockflow.order_service.repository.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.stockflow.com.inventry.ProductResponse;
import com.stockflow.order_service.client.InventoryGrpcClient;

/**
 * GrpcClientDemo
 */
@Component
public class GrpcClientDemo implements CommandLineRunner {

    private final InventoryGrpcClient client;

    public GrpcClientDemo(InventoryGrpcClient client) {
        this.client = client;
    }

    @Override
    public void run(String... args) {

        ProductResponse product =
            client.getProduct("P101");

        System.out.println("Product ID: "
            + product.getProductId());

        System.out.println("Product Name: "
            + product.getName());

        System.out.println("Available Quantity: "
            + product.getAvailableQuantity());

        System.out.println("Price: "
            + product.getPriceInPaise());

        System.out.println("All products:");

        client.listProducts().forEach(p ->
            System.out.println(
                p.getProductId() + " - " + p.getName()
            )
        );
    }
}