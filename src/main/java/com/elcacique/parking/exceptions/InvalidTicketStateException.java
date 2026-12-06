package com.elcacique.parking.exceptions;

public class InvalidTicketStateException extends ParkingException {

    public InvalidTicketStateException(String message) {
        super(message);
    }
}
