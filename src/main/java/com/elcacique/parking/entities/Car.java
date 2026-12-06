package com.elcacique.parking.entities;

public class Car extends Vehicle {

    private static final long FRACTION_RATE = 1200L;
    private static final long DAILY_MAX_RATE = 25000L;
    private static final String PLATE_PATTERN = "^[A-Z]{3}[0-9]{3}$";

    public Car(String plate) {
        super(plate);
    }

    @Override
    public long getFractionRate() {
        return FRACTION_RATE;
    }

    @Override
    public long getDailyMaxRate() {
        return DAILY_MAX_RATE;
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.CAR_SPOT;
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.CAR;
    }

    @Override
    public boolean hasValidPlateFormat(String normalizedPlate) {
        return normalizedPlate != null && normalizedPlate.matches(PLATE_PATTERN);
    }
}
