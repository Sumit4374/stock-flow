package com.stockflow.inventory_service.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.stockflow.com.inventry.GetProductRequest;
import com.stockflow.com.inventry.InventoryServiceGrpc;
import com.stockflow.com.inventry.ListProductRequest;
import com.stockflow.com.inventry.ProductResponse;
import com.stockflow.com.inventry.ReleaseStockRequest;
import com.stockflow.com.inventry.ReleaseStockResponse;
import com.stockflow.com.inventry.ReserveStockRequest;
import com.stockflow.com.inventry.ReserveStockResponse;
import com.stockflow.com.inventry.StockRequest;
import com.stockflow.com.inventry.StockResponse;
import com.stockflow.com.inventry.InventoryServiceGrpc.InventoryServiceBlockingStub;
import com.stockflow.inventory_service.grpc.InventoryGrpcService;
import com.stockflow.inventory_service.repository.InventoryRepository;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;

public class InventoryGrpcServiceTest {

	private Server server;
	private ManagedChannel channel;
	private InventoryServiceBlockingStub stub;

	@BeforeEach
	void setUp() throws IOException {
		InventoryRepository repository = new InventoryRepository();
		repository.initializedInventory();
		InventoryService service = new InventoryService(repository);
		InventoryGrpcService grpcService = new InventoryGrpcService(service);
		String serverName = InProcessServerBuilder.generateName();
		server = InProcessServerBuilder
				.forName(serverName)
				.directExecutor()
				.addService(grpcService)
				.build().start();
		channel = InProcessChannelBuilder
				.forName(serverName)
				.directExecutor()
				.build();
		stub = InventoryServiceGrpc.newBlockingStub(channel);
	}

	@AfterEach
	void cleanUp() throws InterruptedException {
		if (channel != null) {
			channel.shutdown();
			channel.awaitTermination(5, TimeUnit.SECONDS);
		}
		if (server != null) {
			server.shutdown();
			server.awaitTermination(5, TimeUnit.SECONDS);
		}
	}

	// Fresh deadline for every RPC
	private InventoryServiceGrpc.InventoryServiceBlockingStub client() {

		return stub.withDeadlineAfter(
				5, TimeUnit.SECONDS);
	}

	// ====================================
	// GET PRODUCT
	// ====================================

	@Test
	void shouldGetProduct() {

		ProductResponse response = client().getProduct(
				GetProductRequest.newBuilder()
						.setProductId("P101")
						.build());

		assertEquals("P101", response.getProductId());
		assertEquals("Keyboard", response.getName());
		assertEquals(50, response.getAvailableQuantity());
		assertEquals(150000L, response.getPriceInPaise());
	}

	@Test
	void shouldReturnNotFound() {

		StatusRuntimeException exception = assertThrows(
				StatusRuntimeException.class,
				() -> client().getProduct(
						GetProductRequest.newBuilder()
								.setProductId("P999")
								.build()));

		assertEquals(
				Status.Code.NOT_FOUND,
				exception.getStatus().getCode());
	}

	// ====================================
	// CHECK STOCK
	// ====================================

	@Test
	void shouldReturnAvailableStock() {

		StockResponse response = client().checkStock(
				StockRequest.newBuilder()
						.setProductId("P101")
						.setQuantity(5)
						.build());

		assertTrue(response.getAvailable());

		assertEquals(
				50,
				response.getAvailableQuantity());
	}

	@Test
	void shouldReturnUnavailableStock() {

		StockResponse response = client().checkStock(
				StockRequest.newBuilder()
						.setProductId("P101")
						.setQuantity(100)
						.build());

		assertFalse(response.getAvailable());

		assertEquals(
				50,
				response.getAvailableQuantity());
	}

	@Test
	void shouldRejectInvalidQuantity() {

		StatusRuntimeException exception = assertThrows(
				StatusRuntimeException.class,
				() -> client().checkStock(
						StockRequest.newBuilder()
								.setProductId("P101")
								.setQuantity(-5)
								.build()));

		assertEquals(
				Status.Code.INVALID_ARGUMENT,
				exception.getStatus().getCode());
	}

	// ====================================
	// RESERVE STOCK
	// ====================================

	@Test
	void shouldReserveStock() {

		ReserveStockResponse response = client().reserveStock(
				ReserveStockRequest.newBuilder()
						.setProductId("P101")
						.setQuantity(5)
						.setOrderId("ORD-001")
						.build());

		assertTrue(response.getReserved());

		assertFalse(
				response.getReservationId().isBlank());

		assertEquals(45, getAvailableQuantity("P101"));
	}

	@Test
	void shouldRejectInsufficientStock() {

		StatusRuntimeException exception = assertThrows(
				StatusRuntimeException.class,
				() -> client().reserveStock(
						ReserveStockRequest.newBuilder()
								.setProductId("P101")
								.setQuantity(100)
								.setOrderId("ORD-002")
								.build()));

		assertEquals(
				Status.Code.FAILED_PRECONDITION,
				exception.getStatus().getCode());

		assertEquals(50, getAvailableQuantity("P101"));
	}

	@Test
	void shouldHandleDuplicateReservation() {

		ReserveStockRequest request = ReserveStockRequest.newBuilder()
				.setProductId("P101")
				.setQuantity(5)
				.setOrderId("ORD-003")
				.build();

		ReserveStockResponse first = client().reserveStock(request);

		ReserveStockResponse second = client().reserveStock(request);

		assertEquals(
				first.getReservationId(),
				second.getReservationId());

		assertEquals(45, getAvailableQuantity("P101"));
	}

	@Test
	void shouldRejectConflictingReservation() {

		ReserveStockRequest request = ReserveStockRequest.newBuilder()
				.setProductId("P101")
				.setQuantity(5)
				.setOrderId("ORD-004")
				.build();

		client().reserveStock(request);

		ReserveStockRequest conflictingRequest = request.toBuilder()
				.setQuantity(10)
				.build();

		StatusRuntimeException exception = assertThrows(
				StatusRuntimeException.class,
				() -> client().reserveStock(
						conflictingRequest));

		assertEquals(
				Status.Code.ALREADY_EXISTS,
				exception.getStatus().getCode());

		assertEquals(45, getAvailableQuantity("P101"));
	}

	// ====================================
	// RELEASE STOCK
	// ====================================

	@Test
	void shouldReleaseStock() {

		ReserveStockResponse reservation = client().reserveStock(
				ReserveStockRequest.newBuilder()
						.setProductId("P101")
						.setQuantity(5)
						.setOrderId("ORD-005")
						.build());

		ReleaseStockResponse response = client().releaseStock(
				ReleaseStockRequest.newBuilder()
						.setReservationId(
								reservation.getReservationId())
						.build());

		assertTrue(response.getReleased());

		assertEquals(50, getAvailableQuantity("P101"));
	}

	@Test
	void shouldReleaseStockOnlyOnce() {

		ReserveStockResponse reservation = client().reserveStock(
				ReserveStockRequest.newBuilder()
						.setProductId("P101")
						.setQuantity(5)
						.setOrderId("ORD-006")
						.build());

		ReleaseStockRequest request = ReleaseStockRequest.newBuilder()
				.setReservationId(
						reservation.getReservationId())
				.build();

		assertTrue(
				client().releaseStock(request).getReleased());

		assertTrue(
				client().releaseStock(request).getReleased());

		assertEquals(50, getAvailableQuantity("P101"));
	}

	@Test
	void shouldRejectUnknownReservation() {

		StatusRuntimeException exception = assertThrows(
				StatusRuntimeException.class,
				() -> client().releaseStock(
						ReleaseStockRequest.newBuilder()
								.setReservationId("INVALID-ID")
								.build()));

		assertEquals(
				Status.Code.NOT_FOUND,
				exception.getStatus().getCode());
	}

	// ====================================
	// SERVER STREAMING
	// ====================================

	@Test
	void shouldStreamAllProducts() {

		Iterator<ProductResponse> responses = client().listProducts(
				ListProductRequest.newBuilder()
						.build());

		Set<String> productIds = new HashSet<>();

		int count = 0;

		while (responses.hasNext()) {

			ProductResponse product = responses.next();

			productIds.add(product.getProductId());

			count++;
		}

		assertEquals(4, count);

		assertEquals(
				Set.of("P101", "P102", "P103", "P104"),
				productIds);
	}

	// ====================================
	// HELPER METHOD
	// ====================================

	private int getAvailableQuantity(String productId) {

		return client().getProduct(
				GetProductRequest.newBuilder()
						.setProductId(productId)
						.build())
				.getAvailableQuantity();
	}

	private boolean attemptReservation(String orderId) {
		try {
			ReserveStockResponse response =
					client().reserveStock(
						ReserveStockRequest.newBuilder()
								.setProductId("P101")
								.setQuantity(30)
								.setOrderId(orderId)
								.build()
					);
			return response.getReserved();
		} catch (StatusRuntimeException e) {
			if (e.getStatus().getCode()
					== Status.Code.FAILED_PRECONDITION) {
				return false;
			}
			throw e;
		}
	}

	@Test
	void shouldPreventConcurrentOverselling() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			Future<Boolean> first = executor.submit(() -> {

				ready.countDown();
				start.await();

				return attemptReservation("ORD-A");
			});

			Future<Boolean> second = executor.submit(() -> {

				ready.countDown();
				start.await();

				return attemptReservation("ORD-B");
			});

			assertTrue(ready.await(5, TimeUnit.SECONDS));

			start.countDown();

			boolean firstResult = first.get(10, TimeUnit.SECONDS);

			boolean secondResult = second.get(10, TimeUnit.SECONDS);

			int successfulOrders = (firstResult ? 1 : 0)
					+ (secondResult ? 1 : 0);

			assertEquals(1, successfulOrders);

			assertEquals(
					20,
					getAvailableQuantity("P101"));

		} finally {

			start.countDown();
			executor.shutdownNow();
		}
	}
}
