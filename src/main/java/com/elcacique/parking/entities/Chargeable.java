package com.elcacique.parking.entities;

// Convenio electrico de la Alcaldia: aplica solo a carros y motos
public interface Chargeable {

    double PARKING_DISCOUNT_RATE = 0.50;
    long KWH_RATE = 900L;
    double MAX_KWH = 80.0;

    default double getParkingDiscountRate() {
        return PARKING_DISCOUNT_RATE;
    }

    default long calculateEnergyCost(double kwh) {
        return Math.round(kwh * 10.0) * (KWH_RATE / 10L);
    }
}
