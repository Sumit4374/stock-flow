# StockFlow

StockFlow is a multi-module Spring Boot application for order and inventory management. The order service exposes a REST API and communicates with the inventory service over gRPC to look up products and reserve or release stock. The inventory service owns product quantities and reservation operations.

## Architecture

- `order-service`: REST endpoints for creating, listing, retrieving, cancelling, and retrying orders; obtains product information and coordinates stock through gRPC.
- `inventory-service`: gRPC server for product lookup, stock checks, reservations, releases, and product listing.
- `grpc-contract`: shared Protocol Buffers contract used by both services. Generated Java classes are produced during the Maven build.
- Root project: Maven parent that manages versions and builds the modules together.

## Requirements

- JDK 25
- Apache Maven 3.9 or newer

## Build

From the repository root, build all modules:

```bash
mvn clean install
```

Run the tests across the modules with:

```bash
mvn test
```

## Run locally

Start the inventory service first, then start the order service in a separate terminal. The configured addresses are `127.0.0.1:9090` for gRPC and `127.0.0.1:8080` for the REST API.

```bash
mvn -pl inventory-service -am spring-boot:run
```

```bash
mvn -pl order-service spring-boot:run
```

The order service expects the inventory gRPC server to be available at `127.0.0.1:9090`. These defaults are in each module's `src/main/resources/application.yml` and can be changed for a different local setup.

## REST API

Base paths are under `/api/v1`:

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/orders/create-order` | Create an order and initiate stock reservation. |
| `GET` | `/orders` | List orders. |
| `GET` | `/orders/{orderId}` | Retrieve one order. |
| `POST` | `/orders/{orderId}/cancel` | Cancel an order and release reserved stock as applicable. |
| `POST` | `/orders/{orderId}/retry` | Retry processing an order. |
| `GET` | `/products` | List products. |
| `GET` | `/products/{productId}` | Retrieve a product. |

Order creation accepts a JSON body matching `OrderRequest`; request validation is enabled. See `order-service/src/main/java/com/stockflow/order_service/dto/OrderRequest.java` for the exact fields. Responses use `OrderResponse` and include the order status. The service may return `201 Created` for a confirmed order, `202 Accepted` for pending processing, or `409 Conflict` for a failed order.

## gRPC contract

The Protocol Buffers definition is `grpc-contract/src/main/proto/inventry.proto`. It defines product lookup, stock checking, stock reservation and release, and streaming product listing methods. Update this file when changing the service contract; Maven generates the corresponding Java code during the build.

## Project layout

```text
.
├── grpc-contract/       # Shared .proto definitions and generated contract
├── inventory-service/   # Inventory gRPC service
├── order-service/       # Order and product REST API
├── pom.xml              # Maven parent and module configuration
└── README.md
```
