package com.elcacique.parking.services;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.Car;
import com.elcacique.parking.entities.ElectricCar;
import com.elcacique.parking.entities.Motorcycle;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.Suv;
import com.elcacique.parking.exceptions.InvalidDateTimeException;
import com.elcacique.parking.exceptions.InvalidEnergyException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TariffCalculatorTest {

    private final TariffCalculator calculator = new TariffCalculator();

    @Test
    void verificationCase1CarTenMinutesFree() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0001", new Car("ABC123"), LocalDateTime.of(2026, 12, 5, 7, 0));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 7, 10), 0.0);

        assertEquals(10L, detail.getTotalMinutes());
        assertEquals(0, detail.getTotalFractions());
        assertEquals(0L, detail.getTotalAmount());
    }

    @Test
    void verificationCase2CarDayFractions() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0002", new Car("ABC123"), LocalDateTime.of(2026, 12, 5, 7, 30));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 9, 10), 0.0);

        assertEquals(100L, detail.getTotalMinutes());
        assertEquals(7, detail.getTotalFractions());
        assertEquals(0, detail.getNightFractions());
        assertEquals(8400L, detail.getTotalAmount());
    }

    @Test
    void verificationCase3MotorcycleMixedDayAndNightWithRounding() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0003", new Motorcycle("XYZ12D"), LocalDateTime.of(2026, 12, 5, 21, 50));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 22, 20), 0.0);

        assertEquals(30L, detail.getTotalMinutes());
        assertEquals(2, detail.getTotalFractions());
        assertEquals(1, detail.getNightFractions());
        assertEquals(1320L, detail.getBaseParkingCost());
        assertEquals(1350L, detail.getTotalAmount());
    }

    @Test
    void verificationCase4ElectricCarWithDiscountAndEnergy() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0004", new ElectricCar("ELE123"), LocalDateTime.of(2026, 12, 5, 10, 0));
        double kwh = calculator.parseAndValidateKwh("12,5", ticket.getVehicle());
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 12, 15), kwh);

        assertEquals(135L, detail.getTotalMinutes());
        assertEquals(9, detail.getTotalFractions());
        assertEquals(10800L, detail.getBaseParkingCost());
        assertEquals(5400L, detail.getElectricDiscount());
        assertEquals(11250L, detail.getEnergyCost());
        assertEquals(16650L, detail.getTotalAmount());
    }

    @Test
    void elevenMinutesChargesFullFirstFraction() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0005", new Car("ABC123"), LocalDateTime.of(2026, 12, 5, 8, 0));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 8, 11), 0.0);

        assertEquals(1, detail.getTotalFractions());
        assertEquals(1200L, detail.getTotalAmount());
    }

    @Test
    void suvCosts25PercentMoreThanCarAndCapsPer24Hours() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0006", new Suv("SUV123"), LocalDateTime.of(2026, 12, 5, 8, 0));
        // 26 horas = 1 bloque de 24h ($30.000) + 8 fracciones diurnas ($12.000) = $42.000
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 6, 10, 0), 0.0);

        assertEquals(42000L, detail.getBaseParkingCost());
        assertEquals(42000L, detail.getTotalAmount());
    }

    @Test
    void electricCarDiscountAppliesAfter24HourCap() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0007", new ElectricCar("ELE999"), LocalDateTime.of(2026, 12, 5, 8, 0));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 6, 8, 0), 0.0);

        assertEquals(25000L, detail.getBaseParkingCost());
        assertEquals(12500L, detail.getElectricDiscount());
        assertEquals(12500L, detail.getTotalAmount());
    }

    @Test
    void electricWithinTenMinutesOnlyPaysEnergy() throws Exception {
        ParkingTicket ticket = new ParkingTicket("T-0008", new ElectricCar("ELE100"), LocalDateTime.of(2026, 12, 5, 8, 0));
        BillingDetail detail = calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 8, 8), 5.0);

        assertEquals(0L, detail.getBaseParkingCost());
        assertEquals(4500L, detail.getEnergyCost());
        assertEquals(4500L, detail.getTotalAmount());
    }

    @Test
    void rejectsInvalidKwhAndInvalidExitTime() {
        Car standardCar = new Car("ABC123");
        ElectricCar electricCar = new ElectricCar("ELE123");
        ParkingTicket ticket = new ParkingTicket("T-0009", standardCar, LocalDateTime.of(2026, 12, 5, 10, 0));

        assertThrows(InvalidEnergyException.class, () -> calculator.parseAndValidateKwh("5", standardCar));
        assertThrows(InvalidEnergyException.class, () -> calculator.parseAndValidateKwh("80.1", electricCar));
        assertThrows(InvalidEnergyException.class, () -> calculator.parseAndValidateKwh("12.55", electricCar));
        assertThrows(InvalidDateTimeException.class,
                () -> calculator.calculate(ticket, LocalDateTime.of(2026, 12, 5, 9, 59), 0.0));
    }
}
