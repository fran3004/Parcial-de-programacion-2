package com.elcacique.parking.exceptions;

public class VehicleAlreadyParkedException extends ParkingException {

    public VehicleAlreadyParkedException(String message) {
        super(message);
    }
}
