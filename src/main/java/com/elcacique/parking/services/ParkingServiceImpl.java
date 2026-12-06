package com.elcacique.parking.services;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.Car;
import com.elcacique.parking.entities.Chargeable;
import com.elcacique.parking.entities.DailyClosure;
import com.elcacique.parking.entities.ElectricCar;
import com.elcacique.parking.entities.ElectricMotorcycle;
import com.elcacique.parking.entities.LoadResult;
import com.elcacique.parking.entities.Motorcycle;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.SpotType;
import com.elcacique.parking.entities.Suv;
import com.elcacique.parking.entities.TicketStatus;
import com.elcacique.parking.entities.Vehicle;
import com.elcacique.parking.entities.VehicleType;
import com.elcacique.parking.exceptions.DataAccessException;
import com.elcacique.parking.exceptions.InvalidDateTimeException;
import com.elcacique.parking.exceptions.InvalidPlateException;
import com.elcacique.parking.exceptions.ParkingException;
import com.elcacique.parking.exceptions.ParkingFullException;
import com.elcacique.parking.exceptions.TicketNotFoundException;
import com.elcacique.parking.exceptions.VehicleAlreadyParkedException;
import com.elcacique.parking.repositories.ClosureRepository;
import com.elcacique.parking.repositories.TicketRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ParkingServiceImpl implements IParkingService {

    private static final DateTimeFormatter STRICT_DATE_TIME = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private final TicketRepository ticketRepository;
    private final ClosureRepository closureRepository;
    private final PlateValidator plateValidator;
    private final TariffCalculator tariffCalculator;

    private final List<ParkingTicket> tickets;
    private final LoadResult initialLoadResult;
    private int maxTicketNumber;

    public ParkingServiceImpl() throws DataAccessException {
        this(new TicketRepository(), new ClosureRepository());
    }

    public ParkingServiceImpl(TicketRepository ticketRepository, ClosureRepository closureRepository)
            throws DataAccessException {
        this.ticketRepository = ticketRepository;
        this.closureRepository = closureRepository;
        this.plateValidator = new PlateValidator();
        this.tariffCalculator = new TariffCalculator();

        this.initialLoadResult = ticketRepository.load();
        this.tickets = new ArrayList<>(initialLoadResult.getTickets());
        this.maxTicketNumber = initialLoadResult.getMaxTicketNumber();
    }

    @Override
    public LoadResult getInitialLoadResult() {
        return initialLoadResult;
    }

    @Override
    public ParkingTicket registerEntry(String rawPlate, VehicleType vehicleType, boolean electric, LocalDateTime entryTime)
            throws ParkingException {
        if (vehicleType == null) {
            throw new ParkingException("Debe seleccionar el tipo de vehículo.");
        }
        if (entryTime == null) {
            throw new InvalidDateTimeException("Debe indicar la fecha y hora de ingreso.");
        }

        String normalizedPlate = plateValidator.normalize(rawPlate);
        // Si llega una camioneta electrica se registra y cobra como camioneta normal
        boolean applyElectricAgreement = electric && vehicleType != VehicleType.SUV;
        Vehicle vehicle = createVehicle(vehicleType, normalizedPlate, applyElectricAgreement);
        plateValidator.validate(normalizedPlate, vehicle);

        if (findActiveTicketNormalized(normalizedPlate) != null) {
            throw new VehicleAlreadyParkedException(
                    "El vehículo con placa " + normalizedPlate + " ya se encuentra adentro.");
        }

        SpotType spotType = vehicle.getSpotType();
        if (getAvailableSpots(spotType) <= 0) {
            String spotLabel = spotType == SpotType.CAR_SPOT ? "carros y camionetas" : "motos";
            throw new ParkingFullException("No hay cupos disponibles para " + spotLabel + ".");
        }

        LocalDateTime normalizedEntry = entryTime.truncatedTo(ChronoUnit.MINUTES);
        int nextNumber = maxTicketNumber + 1;
        String ticketId = String.format("T-%04d", nextNumber);
        ParkingTicket ticket = new ParkingTicket(ticketId, vehicle, normalizedEntry);

        tickets.add(ticket);
        maxTicketNumber = nextNumber;
        try {
            ticketRepository.saveAll(tickets, maxTicketNumber);
        } catch (DataAccessException e) {
            tickets.remove(ticket);
            maxTicketNumber--;
            throw e;
        }
        return ticket;
    }

    @Override
    public BillingDetail registerExit(String rawPlate, LocalDateTime exitTime, String rawKwh)
            throws ParkingException {
        String normalizedPlate = plateValidator.normalize(rawPlate);
        ParkingTicket ticket = findActiveTicketNormalized(normalizedPlate);
        if (ticket == null) {
            throw new TicketNotFoundException(
                    "No hay ningún vehículo adentro con la placa " + normalizedPlate + ".");
        }
        if (exitTime == null) {
            throw new InvalidDateTimeException("Debe indicar la fecha y hora de salida.");
        }

        LocalDateTime normalizedExit = exitTime.truncatedTo(ChronoUnit.MINUTES);
        double kwh = tariffCalculator.parseAndValidateKwh(rawKwh, ticket.getVehicle());
        BillingDetail detail = tariffCalculator.calculate(ticket, normalizedExit, kwh);

        ticket.close(normalizedExit, kwh, detail.getTotalAmount());
        try {
            ticketRepository.saveAll(tickets, maxTicketNumber);
        } catch (DataAccessException e) {
            restoreActiveState(ticket);
            throw e;
        }
        return detail;
    }

    @Override
    public ParkingTicket voidTicket(String rawPlate, LocalDateTime voidTime) throws ParkingException {
        String normalizedPlate = plateValidator.normalize(rawPlate);
        ParkingTicket ticket = findActiveTicketNormalized(normalizedPlate);
        if (ticket == null) {
            throw new TicketNotFoundException(
                    "No hay ningún vehículo adentro con la placa " + normalizedPlate + ".");
        }
        if (voidTime == null) {
            throw new InvalidDateTimeException("Debe indicar la fecha y hora de anulación.");
        }

        LocalDateTime normalizedVoidTime = voidTime.truncatedTo(ChronoUnit.MINUTES);
        if (normalizedVoidTime.isBefore(ticket.getEntryTime().truncatedTo(ChronoUnit.MINUTES))) {
            throw new InvalidDateTimeException("La fecha de anulación no puede ser anterior al ingreso.");
        }

        ticket.voidTicket(normalizedVoidTime);
        try {
            ticketRepository.saveAll(tickets, maxTicketNumber);
        } catch (DataAccessException e) {
            restoreActiveState(ticket);
            throw e;
        }
        return ticket;
    }

    @Override
    public DailyClosure generateDailyClosure(LocalDate date) throws ParkingException {
        if (date == null) {
            throw new InvalidDateTimeException("Debe seleccionar una fecha para el cierre de caja.");
        }

        int carCount = 0;
        long carTotal = 0L;
        int suvCount = 0;
        long suvTotal = 0L;
        int motorcycleCount = 0;
        long motorcycleTotal = 0L;
        long totalKwhTenths = 0L;
        long energyTotal = 0L;

        for (ParkingTicket ticket : tickets) {
            if (ticket.getStatus() != TicketStatus.CLOSED || ticket.getExitTime() == null) {
                continue;
            }
            if (!ticket.getExitTime().toLocalDate().equals(date)) {
                continue;
            }

            Vehicle vehicle = ticket.getVehicle();
            switch (vehicle.getVehicleType()) {
                case CAR -> {
                    carCount++;
                    carTotal += ticket.getTotalAmount();
                }
                case SUV -> {
                    suvCount++;
                    suvTotal += ticket.getTotalAmount();
                }
                case MOTORCYCLE -> {
                    motorcycleCount++;
                    motorcycleTotal += ticket.getTotalAmount();
                }
            }

            if (vehicle instanceof Chargeable chargeable && ticket.getKwh() > 0.0) {
                totalKwhTenths += Math.round(ticket.getKwh() * 10.0);
                energyTotal += chargeable.calculateEnergyCost(ticket.getKwh());
            }
        }

        DailyClosure closure = new DailyClosure(
                date,
                carCount,
                carTotal,
                suvCount,
                suvTotal,
                motorcycleCount,
                motorcycleTotal,
                totalKwhTenths / 10.0,
                energyTotal
        );
        closureRepository.save(closure);
        return closure;
    }

    @Override
    public Path getClosureFilePath(LocalDate date) {
        String fileName = "cierre_" + date.format(DateTimeFormatter.ISO_LOCAL_DATE) + ".txt";
        return ticketRepository.getDataDirectory().resolve(fileName);
    }

    @Override
    public List<ParkingTicket> getActiveTickets() {
        List<ParkingTicket> active = new ArrayList<>();
        for (ParkingTicket ticket : tickets) {
            if (ticket.isActive()) {
                active.add(ticket);
            }
        }
        return Collections.unmodifiableList(active);
    }

    @Override
    public List<ParkingTicket> getAllTickets() {
        return Collections.unmodifiableList(tickets);
    }

    @Override
    public ParkingTicket findActiveByPlate(String rawPlate) {
        try {
            String normalized = plateValidator.normalize(rawPlate);
            return findActiveTicketNormalized(normalized);
        } catch (InvalidPlateException e) {
            return null;
        }
    }

    @Override
    public int getOccupiedSpots(SpotType spotType) {
        int occupied = 0;
        for (ParkingTicket ticket : tickets) {
            if (ticket.isActive() && ticket.getVehicle().getSpotType() == spotType) {
                occupied++;
            }
        }
        return occupied;
    }

    @Override
    public int getAvailableSpots(SpotType spotType) {
        return spotType.getCapacity() - getOccupiedSpots(spotType);
    }

    @Override
    public LocalDateTime parseDateTime(String text) throws InvalidDateTimeException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidDateTimeException("Debe ingresar una fecha y hora en formato dd/MM/yyyy HH:mm.");
        }
        try {
            return LocalDateTime.parse(text.trim(), STRICT_DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new InvalidDateTimeException("Formato de fecha y hora inválido. Use dd/MM/yyyy HH:mm.");
        }
    }

    private ParkingTicket findActiveTicketNormalized(String normalizedPlate) {
        for (ParkingTicket ticket : tickets) {
            if (ticket.isActive() && ticket.getVehicle().getPlate().equals(normalizedPlate)) {
                return ticket;
            }
        }
        return null;
    }

    private Vehicle createVehicle(VehicleType type, String plate, boolean electric) {
        return switch (type) {
            case CAR -> electric ? new ElectricCar(plate) : new Car(plate);
            case SUV -> new Suv(plate);
            case MOTORCYCLE -> electric ? new ElectricMotorcycle(plate) : new Motorcycle(plate);
        };
    }

    private void restoreActiveState(ParkingTicket ticket) {
        int index = tickets.indexOf(ticket);
        if (index >= 0) {
            tickets.set(index, new ParkingTicket(ticket.getId(), ticket.getVehicle(), ticket.getEntryTime()));
        }
    }
}
