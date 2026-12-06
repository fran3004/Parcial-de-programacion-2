package com.elcacique.parking.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ParkingTicket {

    public static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String id;
    private final Vehicle vehicle;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double kwh;
    private long totalAmount;
    private TicketStatus status;

    public ParkingTicket(String id, Vehicle vehicle, LocalDateTime entryTime) {
        this.id = id;
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.status = TicketStatus.ACTIVE;
    }

    public ParkingTicket(String id, Vehicle vehicle, LocalDateTime entryTime,
                         LocalDateTime exitTime, double kwh, long totalAmount, TicketStatus status) {
        this.id = id;
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.kwh = kwh;
        this.totalAmount = totalAmount;
        this.status = status;
    }

    public void close(LocalDateTime exitTime, double kwh, long totalAmount) {
        this.exitTime = exitTime;
        this.kwh = kwh;
        this.totalAmount = totalAmount;
        this.status = TicketStatus.CLOSED;
    }

    public void voidTicket(LocalDateTime voidTime) {
        this.exitTime = voidTime;
        this.kwh = 0.0;
        this.totalAmount = 0L;
        this.status = TicketStatus.VOIDED;
    }

    public String getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public double getKwh() {
        return kwh;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    // Genera la linea exacta para guardar en datos/tickets.csv
    public String toLine() {
        String electricFlag = vehicle.isElectric() ? "S" : "N";
        String entryText = entryTime.format(DATE_TIME_FORMAT);

        if (status == TicketStatus.ACTIVE) {
            return String.join(";",
                    id,
                    vehicle.getPlate(),
                    vehicle.getVehicleType().getCsvCode(),
                    electricFlag,
                    entryText,
                    "-",
                    "-",
                    "-",
                    status.getCsvCode());
        }

        String exitText = exitTime.format(DATE_TIME_FORMAT);
        String kwhText = String.format(Locale.US, "%.1f", kwh);
        return String.join(";",
                id,
                vehicle.getPlate(),
                vehicle.getVehicleType().getCsvCode(),
                electricFlag,
                entryText,
                exitText,
                kwhText,
                String.valueOf(totalAmount),
                status.getCsvCode());
    }

    @Override
    public String toString() {
        return "ParkingTicket{id='" + id + "', vehicle=" + vehicle + ", status=" + status + "}";
    }
}
