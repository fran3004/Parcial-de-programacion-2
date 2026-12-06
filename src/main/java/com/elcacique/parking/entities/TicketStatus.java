package com.elcacique.parking.entities;

public enum TicketStatus {
    ACTIVE("ACTIVO"),
    CLOSED("CERRADO"),
    VOIDED("ANULADO");

    private final String csvCode;

    TicketStatus(String csvCode) {
        this.csvCode = csvCode;
    }

    public String getCsvCode() {
        return csvCode;
    }

    public static TicketStatus fromCsvCode(String code) {
        for (TicketStatus status : values()) {
            if (status.csvCode.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
