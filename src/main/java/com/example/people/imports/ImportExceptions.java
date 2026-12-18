package com.example.people.imports;

import com.example.people.common.error.ConflictException;
import com.example.people.common.error.NotFoundException;
import lombok.Getter;

import java.util.UUID;

final class ImportExceptions {

    private ImportExceptions() {
    }

    static class ImportAlreadyRunningException extends ConflictException {
        ImportAlreadyRunningException() {
            super("Another import is already running. Only one import can run at a time.");
        }
    }

    static class ImportJobNotFoundException extends NotFoundException {
        ImportJobNotFoundException(UUID id) {
            super("Import %s not found".formatted(id));
        }
    }

    /**
     * A single row cannot be turned into a person.
     */
    static class CsvRowException extends RuntimeException {
        CsvRowException(String message) {
            super(message);
        }
    }

    /**
     * Aborts the import; thrown out of the transactional method so everything is rolled back.
     */
    @Getter
    static class ImportFailedException extends RuntimeException {

        private final long processedRows;

        ImportFailedException(String message, long processedRows, Throwable cause) {
            super(message, cause);
            this.processedRows = processedRows;
        }
    }
}
