package com.elcacique.parking.services;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.DailyClosure;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.SpotType;
import com.elcacique.parking.entities.TicketStatus;
import com.elcacique.parking.entities.VehicleType;
import com.elcacique.parking.exceptions.InvalidPlateException;
import com.elcacique.parking.exceptions.ParkingFullException;
import com.elcacique.parking.exceptions.TicketNotFoundException;
import com.elcacique.parking.exceptions.VehicleAlreadyParkedException;
import com.elcacique.parking.repositories.ClosureRepository;
import com.elcacique.parking.repositories.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParkingServiceAndPersistenceTest {

    @TempDir
    Path tempDir;

    private ParkingServiceImpl createService() throws Exception {
        return new ParkingServiceImpl(new TicketRepository(tempDir), new ClosureRepository(tempDir));
    }

    @Test
    void normalizesPlatesRejectsInvalidAndAllowsReentryAfterExit() throws Exception {
        ParkingServiceImpl service = createService();

        ParkingTicket first = service.registerEntry("abc-123", VehicleType.CAR, false,
                LocalDateTime.of(2026, 12, 5, 7, 30));
        assertEquals("T-0001", first.getId());
        assertEquals("ABC123", first.getVehicle().getPlate());

        assertThrows(VehicleAlreadyParkedException.class, () ->
                service.registerEntry("ABC 123", VehicleType.CAR, false, LocalDateTime.of(2026, 12, 5, 8, 0)));
        assertThrows(InvalidPlateException.class, () ->
                service.registerEntry("AÑC123", VehicleType.CAR, false, LocalDateTime.of(2026, 12, 5, 8, 0)));
        assertThrows(InvalidPlateException.class, () ->
                service.registerEntry("ABC123", VehicleType.MOTORCYCLE, false, LocalDateTime.of(2026, 12, 5, 8, 0)));

        BillingDetail detail = service.registerExit("ABC 123", LocalDateTime.of(2026, 12, 5, 9, 10), "");
        assertEquals(8400L, detail.getTotalAmount());

        ParkingTicket second = service.registerEntry("abc123", VehicleType.CAR, false,
                LocalDateTime.of(2026, 12, 5, 11, 0));
        assertEquals("T-0002", second.getId());
    }

    @Test
    void suvRequestedAsElectricIsRegisteredAsStandardSuv() throws Exception {
        ParkingServiceImpl service = createService();
        ParkingTicket ticket = service.registerEntry("JKL-456", VehicleType.SUV, true,
                LocalDateTime.of(2026, 12, 5, 8, 0));

        assertFalse(ticket.getVehicle().isElectric());
        assertEquals(VehicleType.SUV, ticket.getVehicle().getVehicleType());
        assertTrue(ticket.toLine().contains(";CAMIONETA;N;"));
    }

    @Test
    void enforcesCarAndMotorcycleCapacities() throws Exception {
        ParkingServiceImpl service = createService();
        LocalDateTime time = LocalDateTime.of(2026, 12, 5, 8, 0);

        for (int i = 0; i < 40; i++) {
            String plate = String.format("CAR%03d", i);
            VehicleType type = (i % 2 == 0) ? VehicleType.CAR : VehicleType.SUV;
            service.registerEntry(plate, type, false, time);
        }
        assertEquals(0, service.getAvailableSpots(SpotType.CAR_SPOT));
        assertThrows(ParkingFullException.class, () ->
                service.registerEntry("CAR999", VehicleType.CAR, false, time));

        for (int i = 0; i < 25; i++) {
            String plate = String.format("MOT%02dA", i);
            service.registerEntry(plate, VehicleType.MOTORCYCLE, false, time);
        }
        assertEquals(0, service.getAvailableSpots(SpotType.MOTORCYCLE_SPOT));
        assertThrows(ParkingFullException.class, () ->
                service.registerEntry("MOT99Z", VehicleType.MOTORCYCLE, false, time));
    }

    @Test
    void voidTicketFreesSpotAndNeverReusesIdAcrossRestarts() throws Exception {
        ParkingServiceImpl service = createService();
        service.registerEntry("ABC123", VehicleType.CAR, false, LocalDateTime.of(2026, 12, 5, 8, 0));
        ParkingTicket voided = service.voidTicket("ABC123", LocalDateTime.of(2026, 12, 5, 8, 5));

        assertEquals(TicketStatus.VOIDED, voided.getStatus());
        assertEquals(40, service.getAvailableSpots(SpotType.CAR_SPOT));
        assertThrows(TicketNotFoundException.class, () ->
                service.registerExit("ABC123", LocalDateTime.of(2026, 12, 5, 9, 0), ""));

        ParkingServiceImpl reloaded = createService();
        ParkingTicket next = reloaded.registerEntry("ABC123", VehicleType.CAR, false,
                LocalDateTime.of(2026, 12, 5, 9, 0));
        assertEquals("T-0002", next.getId());
    }

    @Test
    void handlesCommentsEmptyLinesCorruptLinesAndErrorLogLineNumbers() throws Exception {
        Path csv = tempDir.resolve("tickets.csv");
        List<String> lines = List.of(
                "# comentario antes del encabezado",
                "",
                "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO",
                "# comentario en el medio",
                "T-0001;ABC123;CARRO;N;04/12/2026 07:30;04/12/2026 09:10;0.0;8400;CERRADO",
                "",
                "T-0005;MALA;CARRO;N;04/12/2026 08:00;-;-;-;ACTIVO",
                "T-0002;XYZ12D;MOTO;S;04/12/2026 23:00;-;-;-;ACTIVO"
        );
        Files.write(csv, lines, StandardCharsets.UTF_8);

        ParkingServiceImpl service = createService();
        assertEquals(2, service.getAllTickets().size());
        assertEquals(1, service.getActiveTickets().size());
        assertTrue(service.getActiveTickets().get(0).getVehicle().isElectric());
        assertTrue(service.getInitialLoadResult().hasWarnings());

        List<String> logLines = Files.readAllLines(tempDir.resolve("errores.log"), StandardCharsets.UTF_8);
        assertEquals(1, logLines.size());
        assertTrue(logLines.get(0).contains("tickets.csv línea 7:"));

        // Aunque la linea T-0005 estuvo danada, el siguiente consecutivo debe ser T-0006
        ParkingTicket next = service.registerEntry("DEF456", VehicleType.CAR, false,
                LocalDateTime.of(2026, 12, 5, 10, 0));
        assertEquals("T-0006", next.getId());
    }

    @Test
    void renamesFileWhenHeaderIsInvalidWithoutOverwriting() throws Exception {
        Path csv = tempDir.resolve("tickets.csv");
        Files.writeString(csv, "ENCABEZADO;INCORRECTO\nT-0001;ABC123\n", StandardCharsets.UTF_8);

        ParkingServiceImpl service = createService();
        String backupName = service.getInitialLoadResult().getRenamedInvalidFile();
        assertNotNull(backupName);
        assertTrue(backupName.startsWith("tickets_invalido_"));
        assertTrue(Files.exists(tempDir.resolve(backupName)));

        List<String> newCsvLines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        assertEquals(TicketRepository.CSV_HEADER, newCsvLines.get(0));
    }

    @Test
    void generatesExactDailyClosureByExitDateAndHandlesEmptyDays() throws Exception {
        ParkingServiceImpl service = createService();

        // Entra el 04/12 y sale el 05/12 -> cuenta en el cierre del 05/12
        service.registerEntry("ELE123", VehicleType.CAR, true, LocalDateTime.of(2026, 12, 4, 23, 0));
        service.registerExit("ELE123", LocalDateTime.of(2026, 12, 5, 1, 0), "10,5");

        // Anulado del 05/12 -> no cuenta
        service.registerEntry("JKL456", VehicleType.SUV, false, LocalDateTime.of(2026, 12, 5, 8, 0));
        service.voidTicket("JKL456", LocalDateTime.of(2026, 12, 5, 8, 5));

        // Moto cerrada el 05/12
        service.registerEntry("XYZ12D", VehicleType.MOTORCYCLE, false, LocalDateTime.of(2026, 12, 5, 21, 50));
        service.registerExit("XYZ12D", LocalDateTime.of(2026, 12, 5, 22, 20), "");

        DailyClosure closure = service.generateDailyClosure(LocalDate.of(2026, 12, 5));
        assertEquals(1, closure.getCarCount());
        assertEquals(0, closure.getSuvCount());
        assertEquals(1, closure.getMotorcycleCount());
        assertEquals(10.5, closure.getTotalKwh(), 0.001);
        assertEquals(9450L, closure.getEnergyTotal());

        Path closureFile = service.getClosureFilePath(LocalDate.of(2026, 12, 5));
        List<String> fileLines = Files.readAllLines(closureFile, StandardCharsets.UTF_8);
        assertEquals("CIERRE;05/12/2026", fileLines.get(0));
        assertTrue(fileLines.get(4).equals("ENERGIA;10.5;9450"));

        // Dia sin movimientos genera archivo igual con ceros
        service.generateDailyClosure(LocalDate.of(2026, 12, 6));
        List<String> emptyLines = Files.readAllLines(service.getClosureFilePath(LocalDate.of(2026, 12, 6)),
                StandardCharsets.UTF_8);
        assertEquals("CIERRE;06/12/2026", emptyLines.get(0));
        assertEquals("ENERGIA;0.0;0", emptyLines.get(4));
        assertEquals("TOTAL;0;0", emptyLines.get(5));
    }
}
