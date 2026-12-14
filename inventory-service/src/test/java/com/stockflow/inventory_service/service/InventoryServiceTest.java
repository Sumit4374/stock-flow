package com.stockflow.inventory_service.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.stockflow.inventory_service.exceptions.InsufficientStockException;
import com.stockflow.inventory_service.exceptions.ReservationConflictException;
import com.stockflow.inventory_service.model.Reservation;
import com.stockflow.inventory_service.repository.InventoryRepository;


public class InventoryServiceTest {

    private InventoryService service;

    @BeforeEach 
    void setUp(){
        InventoryRepository repository = new InventoryRepository();
        repository.initializedInventory();
        service = new InventoryService(repository);
    }

    @Test 
    void shouldRetriveProduct(){
        assertEquals("Keyboard", service.getProduct("P101").getName());
    }

    @Test
    void shouldCheckStock(){
        assertTrue(service.checkStock("P102",100 ));
        assertFalse(service.checkStock("P103", 100));
    }

    @Test
    void shouldReserveStock(){
        Reservation reservation = service.reserveStock(
            "P101", 5, "ORD-101");
        assertNotNull(reservation.getReservationId());
        assertEquals(
            45, 
            service.getProduct("P101").getAvailableQuantity()
        );
    }
    
    @Test
    void shouldRejectInsuuficientStock(){
        assertThrows(InsufficientStockException.class, 
            () -> service.reserveStock("P101", 100, "ORD_102")
        );
    }

    @Test
    void shouldPreventDuplicateReservatin(){
        Reservation first = service.reserveStock("P101", 5, "ORD-103");
        Reservation second = service.reserveStock("P101", 5, "ORD-103");
        assertEquals(first.getReservationId(), second.getReservationId());
        assertEquals(
            45, service.getProduct("P101").getAvailableQuantity()
        );
    }

    @Test
    void shouldReleaseStockOnlyOnce() {

        Reservation reservation =
                service.reserveStock("P101", 5, "ORD-004");

        service.releaseStock(reservation.getReservationId());

        service.releaseStock(reservation.getReservationId());

        assertEquals(
                50,
                service.getProduct("P101")
                       .getAvailableQuantity()
        );
    }

    @Test
    void shouldRejectInvalidQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.reserveStock(
                        "P101", -5, "ORD-005"
                )
        );
    }

    @Test
    void shouldRejectConflictingReservation() {

        service.reserveStock("P101", 5, "ORD-006");

        assertThrows(
                ReservationConflictException.class,
                () -> service.reserveStock(
                        "P101", 10, "ORD-006"
                )
        );
    }

    @Test
    void shouldProtectOriginalProduct() {

        service.getProduct("P101")
               .setAvailableQuantity(10000);

        assertEquals(
                50,
                service.getProduct("P101")
                       .getAvailableQuantity()
        );
    }
}
