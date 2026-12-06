package com.elcacique.parking.entities;

public class Motorcycle extends Vehicle {

    private static final long FRACTION_RATE = 600L;
    private static final long DAILY_MAX_RATE = 10000L;
    private static final String PLATE_PATTERN = "^[A-Z]{3}[0-9]{2}[A-Z]$";

    public Motorcycle(String plate) {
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
        return SpotType.MOTORCYCLE_SPOT;
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.MOTORCYCLE;
    }

    @Override
    public boolean hasValidPlateFormat(String normalizedPlate) {
        return normalizedPlate != null && normalizedPlate.matches(PLATE_PATTERN);
    }
}
