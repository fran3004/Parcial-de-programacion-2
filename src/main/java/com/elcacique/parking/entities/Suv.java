package com.elcacique.parking.entities;

// Ocupa puesto de carro y paga 25% mas por fraccion; no entra en convenio electrico
public class Suv extends Car {

    private static final long DAILY_MAX_RATE = 30000L;

    public Suv(String plate) {
        super(plate);
    }

    @Override
    public long getFractionRate() {
        return (super.getFractionRate() * 125L) / 100L;
    }

    @Override
    public long getDailyMaxRate() {
        return DAILY_MAX_RATE;
    }

    @Override
    public VehicleType getVehicleType() {
        return VehicleType.SUV;
    }
}
