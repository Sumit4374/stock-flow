package com.stockflow.inventory_service.exceptions;

public class ReservationConflictException extends RuntimeException{
    public ReservationConflictException(String message){
        super(message);
    }
}