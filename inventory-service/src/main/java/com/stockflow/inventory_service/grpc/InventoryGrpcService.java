package com.stockflow.inventory_service.grpc;

import java.util.List;

import com.stockflow.com.inventry.GetProductRequest;
import com.stockflow.com.inventry.ListProductRequest;
import com.stockflow.com.inventry.ProductResponse;
import com.stockflow.com.inventry.ReleaseStockRequest;
import com.stockflow.com.inventry.ReleaseStockResponse;
import com.stockflow.com.inventry.ReserveStockRequest;
import com.stockflow.com.inventry.ReserveStockResponse;
import com.stockflow.com.inventry.StockRequest;
import com.stockflow.com.inventry.StockResponse;
import com.stockflow.com.inventry.InventoryServiceGrpc.InventoryServiceImplBase;
import com.stockflow.inventory_service.exceptions.InsufficientStockException;
import com.stockflow.inventory_service.exceptions.ProductNotFoundException;
import com.stockflow.inventory_service.exceptions.ReservationConflictException;
import com.stockflow.inventory_service.exceptions.ReservationNotFoundException;
import com.stockflow.inventory_service.model.Product;
import com.stockflow.inventory_service.model.Reservation;
import com.stockflow.inventory_service.service.InventoryService;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
public class InventoryGrpcService extends InventoryServiceImplBase {

	private final InventoryService service;

	public InventoryGrpcService(InventoryService service) {
		this.service = service;
	}

	private void handleException(Exception exception, StreamObserver<?> responseObserver) {
		Status status;
		if (exception instanceof ProductNotFoundException || exception instanceof ReservationNotFoundException) {
			status = Status.NOT_FOUND;
		} else if (exception instanceof IllegalArgumentException) {
			status = Status.INVALID_ARGUMENT;
		} else if (exception instanceof InsufficientStockException) {
			status = Status.FAILED_PRECONDITION;
		} else if (exception instanceof ReservationConflictException) {
			status = Status.ALREADY_EXISTS;
		} else {
			responseObserver.onError(
					Status.INTERNAL
							.withDescription("Internal Server Error")
							.asRuntimeException());
			return;
		}
		responseObserver.onError(
				status.withDescription(exception.getMessage())
						.asRuntimeException());
	}

	@Override
	public void getProduct(GetProductRequest request, StreamObserver<ProductResponse> responseObserver) {
		try {
			Product product = service.getProduct(request.getProductId());
			ProductResponse response = ProductResponse.newBuilder()
					.setProductId(product.getProductId())
					.setAvailableQuantity(product.getAvailableQuantity())
					.setName(product.getName())
					.setPriceInPaise(product.getPriceInPaise())
					.build();
			responseObserver.onNext(response);
			responseObserver.onCompleted();
		} catch (Exception e) {
			handleException(e, responseObserver);
		}
	}

	@Override
	public void checkStock(StockRequest request, StreamObserver<StockResponse> responseObserver) {
		try {
			int quantity = request.getQuantity();
			if(quantity <= 0){
				throw new IllegalArgumentException(
					"Quantity must be greater than 0"
				);
			}			
			Product product = service.getProduct(request.getProductId());
			StockResponse response = StockResponse.newBuilder()
										.setAvailable(product.getAvailableQuantity() >= quantity)
										.setAvailableQuantity(product.getAvailableQuantity())
										.build();
			responseObserver.onNext(response);
			responseObserver.onCompleted();
		} catch (Exception e) {
			handleException(e, responseObserver);
		}
	}

	@Override
	public void reserveStock(ReserveStockRequest request, StreamObserver<ReserveStockResponse> responseObserver) {
		try {
			Reservation reservation = service.reserveStock(
				request.getProductId(), 
				request.getQuantity(), 
				request.getOrderId()
			);
			ReserveStockResponse response = ReserveStockResponse.newBuilder()
												.setReserved(true)
												.setReservationId(reservation.getReservationId())
												.setMessage("Stock Reserved Successfully")
												.build();
			responseObserver.onNext(response);
			responseObserver.onCompleted();
		} catch (Exception e) {
			handleException(e, responseObserver);
		}
	}

	@Override
	public void releaseStock(ReleaseStockRequest request, StreamObserver<ReleaseStockResponse> responseObserver) {
		try {
			boolean released = service.releaseStock(
				request.getReservationId()
			);
			ReleaseStockResponse response = ReleaseStockResponse.newBuilder()
												.setReleased(released)
												.build();
			responseObserver.onNext(response);
			responseObserver.onCompleted();
		} catch (Exception e) {
			handleException(e, responseObserver);
		}
	}

	@Override
	public void listProducts(ListProductRequest request, StreamObserver<ProductResponse> responseObserver) {
		try {
			List<Product> list = service.listProducts();
			for (Product product : list) {
				ProductResponse response = ProductResponse.newBuilder()
					.setProductId(product.getProductId())
					.setAvailableQuantity(product.getAvailableQuantity())
					.setName(product.getName())
					.setPriceInPaise(product.getPriceInPaise())
					.build();
				responseObserver.onNext(response);
			}
			responseObserver.onCompleted();
		} catch (Exception e) {
			handleException(e, responseObserver);
		}
	}
}
