package com.elcacique.parking.entities;

public enum VehicleType {
    CAR("CARRO", "Carro"),
    SUV("CAMIONETA", "Camioneta"),
    MOTORCYCLE("MOTO", "Moto");

    private final String csvCode;
    private final String label;

    VehicleType(String csvCode, String label) {
        this.csvCode = csvCode;
        this.label = label;
    }

    public String getCsvCode() {
        return csvCode;
    }

    public String getLabel() {
        return label;
    }

    public static VehicleType fromCsvCode(String code) {
        for (VehicleType type : values()) {
            if (type.csvCode.equals(code)) {
                return type;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}
