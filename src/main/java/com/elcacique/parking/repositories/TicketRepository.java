package com.elcacique.parking.repositories;

import com.elcacique.parking.entities.Car;
import com.elcacique.parking.entities.Chargeable;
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

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TicketRepository {

    public static final String CSV_HEADER = "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO";

    private static final String TICKETS_FILE_NAME = "tickets.csv";
    private static final String ERRORS_LOG_NAME = "errores.log";
    private static final String LAST_ID_COMMENT_PREFIX = "# ultimo_id:";

    private static final DateTimeFormatter STRICT_DATE_TIME = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter LOG_TIMESTAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter INVALID_BACKUP_SUFFIX = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final Pattern TICKET_ID_PATTERN = Pattern.compile("^T-([0-9]{4,})$");
    private static final Pattern CSV_KWH_PATTERN = Pattern.compile("^[0-9]+(\\.[0-9])?$");

    private final Path dataDirectory;
    private final Path ticketsFile;
    private final Path errorsLogFile;

    public TicketRepository() {
        this(Path.of("datos"));
    }

    public TicketRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.ticketsFile = dataDirectory.resolve(TICKETS_FILE_NAME);
        this.errorsLogFile = dataDirectory.resolve(ERRORS_LOG_NAME);
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public Path getTicketsFile() {
        return ticketsFile;
    }

    public Path getErrorsLogFile() {
        return errorsLogFile;
    }

    public LoadResult load() throws DataAccessException {
        ensureDirectoryExists();

        if (!Files.exists(ticketsFile)) {
            writeEmptyTicketsFile();
            return new LoadResult(List.of(), 0, null, List.of());
        }

        List<String> allLines = readAllLinesUtf8();
        List<ParkingTicket> validTickets = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> activePlates = new HashSet<>();

        int occupiedCarSpots = 0;
        int occupiedMotoSpots = 0;
        int maxTicketNumber = 0;
        boolean headerFound = false;

        for (int i = 0; i < allLines.size(); i++) {
            int lineNumber = i + 1;
            String rawLine = allLines.get(i);
            if (i == 0 && rawLine.startsWith("\uFEFF")) {
                rawLine = rawLine.substring(1);
            }

            String trimmed = rawLine.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            if (trimmed.startsWith("#")) {
                maxTicketNumber = Math.max(maxTicketNumber, extractLastIdFromComment(trimmed));
                continue;
            }

            if (!headerFound) {
                if (!trimmed.equals(CSV_HEADER)) {
                    String renamedName = renameInvalidFile();
                    writeEmptyTicketsFile();
                    String warning = "El encabezado de tickets.csv es inválido. El archivo fue renombrado a "
                            + renamedName + " y se inició uno nuevo.";
                    warnings.add(warning);
                    return new LoadResult(List.of(), 0, renamedName, warnings);
                }
                headerFound = true;
                continue;
            }

            String[] parts = rawLine.split(";", -1);
            if (parts.length > 0) {
                maxTicketNumber = Math.max(maxTicketNumber, extractTicketNumber(parts[0].trim()));
            }

            try {
                ParkingTicket ticket = parseTicketLine(parts, seenIds, activePlates, occupiedCarSpots, occupiedMotoSpots);
                validTickets.add(ticket);
                seenIds.add(ticket.getId());

                if (ticket.isActive()) {
                    activePlates.add(ticket.getVehicle().getPlate());
                    if (ticket.getVehicle().getSpotType() == SpotType.CAR_SPOT) {
                        occupiedCarSpots++;
                    } else {
                        occupiedMotoSpots++;
                    }
                }
            } catch (IllegalArgumentException e) {
                logLineError(lineNumber, e.getMessage());
                warnings.add("Línea " + lineNumber + " descartada: " + e.getMessage());
            }
        }

        if (!headerFound) {
            String renamedName = renameInvalidFile();
            writeEmptyTicketsFile();
            String warning = "El archivo tickets.csv no contenía encabezado válido. Fue renombrado a "
                    + renamedName + " y se inició uno nuevo.";
            warnings.add(warning);
            return new LoadResult(List.of(), 0, renamedName, warnings);
        }

        return new LoadResult(validTickets, maxTicketNumber, null, warnings);
    }

    public void saveAll(List<ParkingTicket> tickets, int maxTicketNumber) throws DataAccessException {
        ensureDirectoryExists();
        int maxValidId = 0;
        for (ParkingTicket ticket : tickets) {
            maxValidId = Math.max(maxValidId, extractTicketNumber(ticket.getId()));
        }

        try (BufferedWriter writer = Files.newBufferedWriter(ticketsFile, StandardCharsets.UTF_8)) {
            // Conserva el consecutivo mas alto si alguna linea danada tuvo un ID mayor
            if (maxTicketNumber > maxValidId) {
                writer.write(LAST_ID_COMMENT_PREFIX + maxTicketNumber);
                writer.newLine();
            }
            writer.write(CSV_HEADER);
            writer.newLine();
            for (ParkingTicket ticket : tickets) {
                writer.write(ticket.toLine());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new DataAccessException("No se pudo guardar el archivo de tickets.", e);
        }
    }

    private ParkingTicket parseTicketLine(String[] parts, Set<String> seenIds, Set<String> activePlates,
                                          int occupiedCarSpots, int occupiedMotoSpots) {
        if (parts.length != 9) {
            throw new IllegalArgumentException("Se esperaban 9 columnas y se encontraron " + parts.length);
        }

        String id = parts[0].trim();
        int ticketNum = extractTicketNumber(id);
        if (ticketNum <= 0) {
            throw new IllegalArgumentException("ID inválido: " + id);
        }
        if (seenIds.contains(id)) {
            throw new IllegalArgumentException("ID duplicado: " + id);
        }

        VehicleType vehicleType = VehicleType.fromCsvCode(parts[2].trim());
        if (vehicleType == null) {
            throw new IllegalArgumentException("Tipo de vehículo inválido: " + parts[2].trim());
        }

        String electricFlag = parts[3].trim();
        if (!"S".equals(electricFlag) && !"N".equals(electricFlag)) {
            throw new IllegalArgumentException("Indicador eléctrico inválido: " + electricFlag);
        }
        boolean electric = "S".equals(electricFlag);
        if (vehicleType == VehicleType.SUV && electric) {
            throw new IllegalArgumentException("Una camioneta no puede tener convenio eléctrico");
        }

        String normalizedPlate = normalizePlate(parts[1].trim());
        Vehicle vehicle = buildVehicle(vehicleType, normalizedPlate, electric);
        if (!vehicle.hasValidPlateFormat(normalizedPlate)) {
            throw new IllegalArgumentException("Placa inválida para " + vehicleType.getCsvCode() + ": " + parts[1].trim());
        }

        LocalDateTime entryTime = parseStrictDateTime(parts[4].trim(), "fecha de ingreso");

        TicketStatus status = TicketStatus.fromCsvCode(parts[8].trim());
        if (status == null) {
            throw new IllegalArgumentException("Estado inválido: " + parts[8].trim());
        }

        String exitField = parts[5].trim();
        String kwhField = parts[6].trim();
        String valueField = parts[7].trim();

        if (status == TicketStatus.ACTIVE) {
            if (!"-".equals(exitField) || !"-".equals(kwhField) || !"-".equals(valueField)) {
                throw new IllegalArgumentException("Un registro ACTIVO debe tener '-' en salida, kWh y valor");
            }
            if (activePlates.contains(normalizedPlate)) {
                throw new IllegalArgumentException("Vehículo duplicado en estado ACTIVO: " + normalizedPlate);
            }
            if (vehicle.getSpotType() == SpotType.CAR_SPOT && occupiedCarSpots >= SpotType.CAR_SPOT.getCapacity()) {
                throw new IllegalArgumentException("Se excede la capacidad de cupos de carros");
            }
            if (vehicle.getSpotType() == SpotType.MOTORCYCLE_SPOT && occupiedMotoSpots >= SpotType.MOTORCYCLE_SPOT.getCapacity()) {
                throw new IllegalArgumentException("Se excede la capacidad de cupos de motos");
            }
            return new ParkingTicket(id, vehicle, entryTime);
        }

        LocalDateTime exitTime = parseStrictDateTime(exitField, "fecha de salida");
        if (exitTime.isBefore(entryTime)) {
            throw new IllegalArgumentException("La fecha de salida es anterior a la de ingreso");
        }

        double kwh = parseCsvKwh(kwhField, vehicle.isElectric());
        long totalValue = parseNonNegativeLong(valueField);

        if (status == TicketStatus.VOIDED) {
            if (kwh != 0.0 || totalValue != 0L) {
                throw new IllegalArgumentException("Un registro ANULADO debe tener kWh 0.0 y valor 0");
            }
        }

        return new ParkingTicket(id, vehicle, entryTime, exitTime, kwh, totalValue, status);
    }

    private Vehicle buildVehicle(VehicleType type, String plate, boolean electric) {
        return switch (type) {
            case CAR -> electric ? new ElectricCar(plate) : new Car(plate);
            case SUV -> new Suv(plate);
            case MOTORCYCLE -> electric ? new ElectricMotorcycle(plate) : new Motorcycle(plate);
        };
    }

    private String normalizePlate(String raw) {
        return raw.replace("-", "").replace(" ", "").toUpperCase();
    }

    private LocalDateTime parseStrictDateTime(String text, String fieldName) {
        try {
            return LocalDateTime.parse(text, STRICT_DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Formato inválido en " + fieldName + ": " + text);
        }
    }

    private double parseCsvKwh(String text, boolean electric) {
        if (!CSV_KWH_PATTERN.matcher(text).matches()) {
            throw new IllegalArgumentException("Formato inválido en kWh: " + text);
        }
        double kwh = Double.parseDouble(text);
        if (kwh < 0.0 || kwh > Chargeable.MAX_KWH) {
            throw new IllegalArgumentException("kWh fuera de rango (0 a 80): " + text);
        }
        if (!electric && kwh > 0.0) {
            throw new IllegalArgumentException("Un vehículo no eléctrico no puede tener kWh");
        }
        return kwh;
    }

    private long parseNonNegativeLong(String text) {
        try {
            long value = Long.parseLong(text);
            if (value < 0) {
                throw new IllegalArgumentException("El valor no puede ser negativo: " + text);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor numérico inválido: " + text);
        }
    }

    private int extractTicketNumber(String id) {
        Matcher matcher = TICKET_ID_PATTERN.matcher(id);
        if (!matcher.matches()) {
            return 0;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int extractLastIdFromComment(String commentLine) {
        if (!commentLine.startsWith(LAST_ID_COMMENT_PREFIX)) {
            return 0;
        }
        try {
            return Integer.parseInt(commentLine.substring(LAST_ID_COMMENT_PREFIX.length()).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void ensureDirectoryExists() throws DataAccessException {
        try {
            Files.createDirectories(dataDirectory);
        } catch (IOException e) {
            throw new DataAccessException("No se pudo crear la carpeta de datos.", e);
        }
    }

    private void writeEmptyTicketsFile() throws DataAccessException {
        try (BufferedWriter writer = Files.newBufferedWriter(ticketsFile, StandardCharsets.UTF_8)) {
            writer.write(CSV_HEADER);
            writer.newLine();
        } catch (IOException e) {
            throw new DataAccessException("No se pudo inicializar el archivo tickets.csv.", e);
        }
    }

    private List<String> readAllLinesUtf8() throws DataAccessException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(ticketsFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            return lines;
        } catch (IOException e) {
            throw new DataAccessException("No se pudo leer el archivo tickets.csv.", e);
        }
    }

    private String renameInvalidFile() throws DataAccessException {
        String timestamp = LocalDateTime.now().format(INVALID_BACKUP_SUFFIX);
        String backupName = "tickets_invalido_" + timestamp + ".csv";
        Path backupPath = dataDirectory.resolve(backupName);
        int suffix = 1;
        while (Files.exists(backupPath)) {
            backupName = "tickets_invalido_" + timestamp + "_" + suffix + ".csv";
            backupPath = dataDirectory.resolve(backupName);
            suffix++;
        }
        try {
            Files.move(ticketsFile, backupPath);
            return backupName;
        } catch (IOException e) {
            throw new DataAccessException("No se pudo renombrar el archivo tickets.csv inválido.", e);
        }
    }

    private void logLineError(int lineNumber, String reason) throws DataAccessException {
        String timestamp = LocalDateTime.now().format(LOG_TIMESTAMP);
        String entry = "[" + timestamp + "] tickets.csv línea " + lineNumber + ": " + reason;
        try (BufferedWriter writer = Files.newBufferedWriter(
                errorsLogFile,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {
            writer.write(entry);
            writer.newLine();
        } catch (IOException e) {
            throw new DataAccessException("No se pudo escribir en errores.log.", e);
        }
    }
}
