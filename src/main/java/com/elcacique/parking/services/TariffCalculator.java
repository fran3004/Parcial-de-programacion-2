package com.elcacique.parking.services;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.Chargeable;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.Vehicle;
import com.elcacique.parking.exceptions.InvalidDateTimeException;
import com.elcacique.parking.exceptions.InvalidEnergyException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;

public class TariffCalculator {

    private static final long FREE_MINUTES = 10L;
    private static final int FRACTION_MINUTES = 15;
    private static final int FRACTIONS_PER_DAY = 96;
    private static final int NIGHT_START_HOUR = 22;
    private static final int NIGHT_END_HOUR = 6;
    private static final long NIGHT_SURCHARGE_PERCENT = 120L;
    private static final long ROUNDING_MULTIPLE = 50L;

    private static final Pattern KWH_INPUT_PATTERN = Pattern.compile("^[0-9]+(\\.[0-9])?$");

    public double parseAndValidateKwh(String rawKwh, Vehicle vehicle) throws InvalidEnergyException {
        String text = rawKwh == null ? "" : rawKwh.trim();

        if (!vehicle.isElectric()) {
            if (text.isEmpty()) {
                return 0.0;
            }
            String normalized = text.replace(',', '.');
            if ("0".equals(normalized) || "0.0".equals(normalized)) {
                return 0.0;
            }
            throw new InvalidEnergyException("Un vehículo que no es eléctrico no puede registrar carga en kWh.");
        }

        if (text.isEmpty()) {
            return 0.0;
        }

        String normalized = text.replace(',', '.');
        if (!KWH_INPUT_PATTERN.matcher(normalized).matches()) {
            throw new InvalidEnergyException("Los kWh deben ser un número positivo con máximo un decimal (ej: 12.5 o 12,5).");
        }

        double kwh = Double.parseDouble(normalized);
        if (kwh > Chargeable.MAX_KWH) {
            throw new InvalidEnergyException("Nadie puede cargar más de 80 kWh.");
        }
        return kwh;
    }

    public BillingDetail calculate(ParkingTicket ticket, LocalDateTime exitTime, double kwh)
            throws InvalidDateTimeException, InvalidEnergyException {
        if (exitTime == null) {
            throw new InvalidDateTimeException("Debe indicar la fecha y hora de salida.");
        }

        LocalDateTime entry = ticket.getEntryTime().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime exit = exitTime.truncatedTo(ChronoUnit.MINUTES);
        if (exit.isBefore(entry)) {
            throw new InvalidDateTimeException("La fecha y hora de salida no puede ser anterior al ingreso.");
        }

        Vehicle vehicle = ticket.getVehicle();
        if (!vehicle.isElectric() && kwh > 0.0) {
            throw new InvalidEnergyException("Un vehículo que no es eléctrico no puede registrar carga en kWh.");
        }
        if (kwh < 0.0 || kwh > Chargeable.MAX_KWH) {
            throw new InvalidEnergyException("Los kWh deben estar entre 0 y 80.");
        }

        long totalMinutes = Duration.between(entry, exit).toMinutes();
        int totalFractions = 0;
        int nightFractions = 0;
        long baseParkingCost = 0L;
        long electricDiscount = 0L;
        long netParkingCost = 0L;

        if (totalMinutes > FREE_MINUTES) {
            totalFractions = (int) ((totalMinutes + FRACTION_MINUTES - 1) / FRACTION_MINUTES);
            long dayRate = vehicle.getFractionRate();
            long nightRate = (dayRate * NIGHT_SURCHARGE_PERCENT) / 100L;
            long dailyMax = vehicle.getDailyMaxRate();

            // Se calcula el tope maximo por cada bloque de 24 horas (96 fracciones) desde el ingreso
            long blockCost = 0L;
            for (int i = 0; i < totalFractions; i++) {
                LocalDateTime fractionStart = entry.plusMinutes((long) i * FRACTION_MINUTES);
                if (isNightHour(fractionStart.getHour())) {
                    nightFractions++;
                    blockCost += nightRate;
                } else {
                    blockCost += dayRate;
                }

                if ((i + 1) % FRACTIONS_PER_DAY == 0 || i == totalFractions - 1) {
                    baseParkingCost += Math.min(blockCost, dailyMax);
                    blockCost = 0L;
                }
            }

            if (vehicle instanceof Chargeable chargeable) {
                electricDiscount = Math.round(baseParkingCost * chargeable.getParkingDiscountRate());
            }
            netParkingCost = baseParkingCost - electricDiscount;
        }

        long energyCost = 0L;
        if (vehicle instanceof Chargeable chargeable && kwh > 0.0) {
            energyCost = chargeable.calculateEnergyCost(kwh);
        }

        long totalAmount = roundUpToMultiple(netParkingCost + energyCost, ROUNDING_MULTIPLE);

        return new BillingDetail(
                ticket,
                totalMinutes,
                totalFractions,
                nightFractions,
                baseParkingCost,
                electricDiscount,
                netParkingCost,
                kwh,
                energyCost,
                totalAmount
        );
    }

    private boolean isNightHour(int hour) {
        return hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR;
    }

    private long roundUpToMultiple(long amount, long multiple) {
        if (amount <= 0L) {
            return 0L;
        }
        return ((amount + multiple - 1L) / multiple) * multiple;
    }
}
