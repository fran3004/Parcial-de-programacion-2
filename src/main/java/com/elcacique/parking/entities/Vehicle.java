package com.elcacique.parking.entities;

public abstract class Vehicle {

    private final String plate;

    protected Vehicle(String plate) {
        this.plate = plate;
    }

    public String getPlate() {
        return plate;
    }

    public boolean isElectric() {
        return this instanceof Chargeable;
    }

    public abstract long getFractionRate();

    public abstract long getDailyMaxRate();

    public abstract SpotType getSpotType();

    public abstract VehicleType getVehicleType();

    public abstract boolean hasValidPlateFormat(String normalizedPlate);

    @Override
    public String toString() {
        return getVehicleType().getLabel() + " [" + plate + "]";
    }
}
