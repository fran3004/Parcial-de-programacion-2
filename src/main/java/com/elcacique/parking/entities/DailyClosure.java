package com.elcacique.parking.entities;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class DailyClosure {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate date;
    private final int carCount;
    private final long carTotal;
    private final int suvCount;
    private final long suvTotal;
    private final int motorcycleCount;
    private final long motorcycleTotal;
    private final double totalKwh;
    private final long energyTotal;
    private final int totalCount;
    private final long grandTotal;

    public DailyClosure(LocalDate date, int carCount, long carTotal, int suvCount, long suvTotal,
                        int motorcycleCount, long motorcycleTotal, double totalKwh, long energyTotal) {
        this.date = date;
        this.carCount = carCount;
        this.carTotal = carTotal;
        this.suvCount = suvCount;
        this.suvTotal = suvTotal;
        this.motorcycleCount = motorcycleCount;
        this.motorcycleTotal = motorcycleTotal;
        this.totalKwh = totalKwh;
        this.energyTotal = energyTotal;
        this.totalCount = carCount + suvCount + motorcycleCount;
        this.grandTotal = carTotal + suvTotal + motorcycleTotal;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getCarCount() {
        return carCount;
    }

    public long getCarTotal() {
        return carTotal;
    }

    public int getSuvCount() {
        return suvCount;
    }

    public long getSuvTotal() {
        return suvTotal;
    }

    public int getMotorcycleCount() {
        return motorcycleCount;
    }

    public long getMotorcycleTotal() {
        return motorcycleTotal;
    }

    public double getTotalKwh() {
        return totalKwh;
    }

    public long getEnergyTotal() {
        return energyTotal;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public long getGrandTotal() {
        return grandTotal;
    }

    public List<String> toFileLines() {
        return List.of(
                "CIERRE;" + date.format(DATE_FORMAT),
                "CARRO;" + carCount + ";" + carTotal,
                "CAMIONETA;" + suvCount + ";" + suvTotal,
                "MOTO;" + motorcycleCount + ";" + motorcycleTotal,
                "ENERGIA;" + String.format(Locale.US, "%.1f", totalKwh) + ";" + energyTotal,
                "TOTAL;" + totalCount + ";" + grandTotal
        );
    }
}
