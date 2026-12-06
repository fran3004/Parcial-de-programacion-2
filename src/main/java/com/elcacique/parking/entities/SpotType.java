package com.elcacique.parking.entities;

public enum SpotType {
    CAR_SPOT(40),
    MOTORCYCLE_SPOT(25);

    private final int capacity;

    SpotType(int capacity) {
        this.capacity = capacity;
    }

    public int getCapacity() {
        return capacity;
    }
}
