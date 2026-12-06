package com.elcacique.parking.services;

import com.elcacique.parking.entities.Vehicle;
import com.elcacique.parking.entities.VehicleType;
import com.elcacique.parking.exceptions.InvalidPlateException;

import java.util.Locale;

public class PlateValidator {

    public String normalize(String rawPlate) throws InvalidPlateException {
        if (rawPlate == null || rawPlate.trim().isEmpty()) {
            throw new InvalidPlateException("Debe ingresar una placa.");
        }
        String normalized = rawPlate.trim()
                .replace("-", "")
                .replace(" ", "")
                .toUpperCase(Locale.ROOT);

        if (normalized.isEmpty()) {
            throw new InvalidPlateException("Debe ingresar una placa válida.");
        }
        if (normalized.contains("Ñ")) {
            throw new InvalidPlateException("La letra Ñ no existe en las placas.");
        }
        return normalized;
    }

    public void validate(String normalizedPlate, Vehicle vehicle) throws InvalidPlateException {
        if (!vehicle.hasValidPlateFormat(normalizedPlate)) {
            if (vehicle.getVehicleType() == VehicleType.MOTORCYCLE) {
                throw new InvalidPlateException(
                        "Placa inválida para moto. Use 3 letras, 2 números y 1 letra (ejemplo: ABC12D).");
            }
            throw new InvalidPlateException(
                    "Placa inválida para " + vehicle.getVehicleType().getLabel().toLowerCase(Locale.ROOT)
                            + ". Use 3 letras y 3 números (ejemplo: ABC123).");
        }
    }
}
