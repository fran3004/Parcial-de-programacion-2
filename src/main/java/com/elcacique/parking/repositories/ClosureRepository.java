package com.elcacique.parking.repositories;

import com.elcacique.parking.entities.DailyClosure;
import com.elcacique.parking.exceptions.DataAccessException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

public class ClosureRepository {

    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final Path dataDirectory;

    public ClosureRepository() {
        this(Path.of("datos"));
    }

    public ClosureRepository(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public Path save(DailyClosure closure) throws DataAccessException {
        try {
            Files.createDirectories(dataDirectory);
            String fileName = "cierre_" + closure.getDate().format(FILE_DATE_FORMAT) + ".txt";
            Path filePath = dataDirectory.resolve(fileName);

            try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                for (String line : closure.toFileLines()) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            return filePath;
        } catch (IOException e) {
            throw new DataAccessException("No se pudo guardar el archivo de cierre de caja.", e);
        }
    }
}
