package com.elcacique.parking.services;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.DailyClosure;
import com.elcacique.parking.entities.LoadResult;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.SpotType;
import com.elcacique.parking.entities.VehicleType;
import com.elcacique.parking.exceptions.InvalidDateTimeException;
import com.elcacique.parking.exceptions.ParkingException;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IParkingService {

    LoadResult getInitialLoadResult();

    ParkingTicket registerEntry(String rawPlate, VehicleType vehicleType, boolean electric, LocalDateTime entryTime)
            throws ParkingException;

    BillingDetail registerExit(String rawPlate, LocalDateTime exitTime, String rawKwh)
            throws ParkingException;

    ParkingTicket voidTicket(String rawPlate, LocalDateTime voidTime)
            throws ParkingException;

    DailyClosure generateDailyClosure(LocalDate date) throws ParkingException;

    Path getClosureFilePath(LocalDate date);

    List<ParkingTicket> getActiveTickets();

    List<ParkingTicket> getAllTickets();

    ParkingTicket findActiveByPlate(String rawPlate);

    int getOccupiedSpots(SpotType spotType);

    int getAvailableSpots(SpotType spotType);

    LocalDateTime parseDateTime(String text) throws InvalidDateTimeException;
}
