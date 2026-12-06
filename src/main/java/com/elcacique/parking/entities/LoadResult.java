package com.elcacique.parking.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LoadResult {

    private final List<ParkingTicket> tickets;
    private final int maxTicketNumber;
    private final String renamedInvalidFile;
    private final List<String> warnings;

    public LoadResult(List<ParkingTicket> tickets, int maxTicketNumber,
                      String renamedInvalidFile, List<String> warnings) {
        this.tickets = new ArrayList<>(tickets);
        this.maxTicketNumber = maxTicketNumber;
        this.renamedInvalidFile = renamedInvalidFile;
        this.warnings = new ArrayList<>(warnings);
    }

    public List<ParkingTicket> getTickets() {
        return Collections.unmodifiableList(tickets);
    }

    public int getMaxTicketNumber() {
        return maxTicketNumber;
    }

    public String getRenamedInvalidFile() {
        return renamedInvalidFile;
    }

    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }

    public boolean hasWarnings() {
        return renamedInvalidFile != null || !warnings.isEmpty();
    }
}
