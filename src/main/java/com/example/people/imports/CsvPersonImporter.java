package com.example.people.imports;

import com.example.people.common.error.ApiException;
import com.example.people.imports.ImportExceptions.CsvRowException;
import com.example.people.imports.ImportExceptions.ImportFailedException;
import com.example.people.person.model.Person;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Imports a whole CSV file in ONE transaction: if any row fails, nothing is stored.
 * <p>
 * Memory stays constant regardless of the file size: the file is streamed record by record,
 * and every {@code batchSize} rows the persistence context is flushed (JDBC batch inserts) and cleared.
 * PESEL uniqueness is enforced by the database unique constraint, not by one query per row.
 * <p>
 * The job is marked {@code COMPLETED} inside the same transaction, so the imported rows and the final status
 * become visible in one atomic commit: a crash can never leave committed rows behind a job that is not completed.
 */
@Service
@RequiredArgsConstructor
public class CsvPersonImporter {

    private static final CSVFormat CSV_FORMAT = CSVFormat.DEFAULT.builder()
            .setTrim(true)
            .setIgnoreEmptyLines(true)
            .build();
    private static final Set<String> HEADER_FIRST_COLUMN = Set.of("TYPE", "TYP");
    private static final int READ_BUFFER_SIZE = 64 * 1024;

    private final EntityManager entityManager;
    private final CsvPersonRowMapper rowMapper;
    private final ImportJobStatusService statusService;
    private final ImportProperties properties;
    private final ImportJobRepository jobRepository;
    private final Clock clock;

    @Transactional
    public long importFile(UUID jobId, Path file) {
        long processedRows = 0;
        long firstRowOfBatch = 1;
        try (CountingInputStream counter = new CountingInputStream(
                new BufferedInputStream(Files.newInputStream(file), READ_BUFFER_SIZE));
             Reader reader = new InputStreamReader(counter, StandardCharsets.UTF_8);
             CSVParser parser = CSV_FORMAT.parse(reader)) {

            ImportProgressTracker tracker = new ImportProgressTracker(jobId, Files.size(file),
                    properties.progressStepPercent(), statusService);

            for (CSVRecord record : parser) {
                long rowNumber = record.getRecordNumber();
                if (rowNumber == 1 && isHeader(record)) {
                    firstRowOfBatch = 2;
                    continue;
                }
                entityManager.persist(mapRow(record, rowNumber, processedRows));
                processedRows++;

                if (processedRows % properties.batchSize() == 0) {
                    flushBatch(firstRowOfBatch, rowNumber, processedRows);
                    firstRowOfBatch = rowNumber + 1;
                }
                tracker.onRowProcessed(processedRows, counter.getCount());
            }
            flushBatch(firstRowOfBatch, parser.getRecordNumber(), processedRows);
            // last statement of the import transaction: committed together with the rows, or rolled back with them
            jobRepository.markCompleted(jobId, ImportStatus.COMPLETED, LocalDateTime.now(clock), processedRows);
            return processedRows;
        } catch (IOException ex) {
            throw new ImportFailedException("Cannot read the file: " + ex.getMessage(), processedRows, ex);
        }
    }

    private Person mapRow(CSVRecord record, long rowNumber, long processedRows) {
        try {
            return rowMapper.map(record);
        } catch (CsvRowException | ApiException ex) {
            throw new ImportFailedException("Row %d: %s".formatted(rowNumber, ex.getMessage()), processedRows, ex);
        }
    }

    private void flushBatch(long fromRow, long toRow, long processedRows) {
        try {
            entityManager.flush();
            entityManager.clear();
        } catch (PersistenceException ex) {
            throw new ImportFailedException("Rows %d-%d could not be saved: %s"
                    .formatted(fromRow, toRow, describe(ex)), processedRows, ex);
        }
    }

    private static boolean isHeader(CSVRecord record) {
        return HEADER_FIRST_COLUMN.contains(record.get(0).trim().toUpperCase(Locale.ROOT));
    }

    private static String describe(PersistenceException ex) {
        if (ex instanceof org.hibernate.exception.ConstraintViolationException violation
                && violation.getConstraintName() != null
                && violation.getConstraintName().toLowerCase(Locale.ROOT).contains("pesel")) {
            return "duplicate PESEL (already in the database or repeated in the file)";
        }
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
