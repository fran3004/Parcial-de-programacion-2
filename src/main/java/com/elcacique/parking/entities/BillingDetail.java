package com.elcacique.parking.entities;

public class BillingDetail {

    private final ParkingTicket ticket;
    private final long totalMinutes;
    private final int totalFractions;
    private final int nightFractions;
    private final long baseParkingCost;
    private final long electricDiscount;
    private final long netParkingCost;
    private final double kwh;
    private final long energyCost;
    private final long totalAmount;

    public BillingDetail(ParkingTicket ticket, long totalMinutes, int totalFractions, int nightFractions,
                         long baseParkingCost, long electricDiscount, long netParkingCost,
                         double kwh, long energyCost, long totalAmount) {
        this.ticket = ticket;
        this.totalMinutes = totalMinutes;
        this.totalFractions = totalFractions;
        this.nightFractions = nightFractions;
        this.baseParkingCost = baseParkingCost;
        this.electricDiscount = electricDiscount;
        this.netParkingCost = netParkingCost;
        this.kwh = kwh;
        this.energyCost = energyCost;
        this.totalAmount = totalAmount;
    }

    public ParkingTicket getTicket() {
        return ticket;
    }

    public long getTotalMinutes() {
        return totalMinutes;
    }

    public int getTotalFractions() {
        return totalFractions;
    }

    public int getNightFractions() {
        return nightFractions;
    }

    public long getBaseParkingCost() {
        return baseParkingCost;
    }

    public long getElectricDiscount() {
        return electricDiscount;
    }

    public long getNetParkingCost() {
        return netParkingCost;
    }

    public double getKwh() {
        return kwh;
    }

    public long getEnergyCost() {
        return energyCost;
    }

    public long getTotalAmount() {
        return totalAmount;
    }
}
