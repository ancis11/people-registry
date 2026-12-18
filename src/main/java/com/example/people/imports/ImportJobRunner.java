package com.example.people.imports;

import com.example.people.config.AsyncConfig;
import com.example.people.imports.ImportExceptions.ImportFailedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.UUID;

/**
 * Runs an import in the background, outside the HTTP request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImportJobRunner {

    private final CsvPersonImporter importer;
    private final ImportJobStatusService statusService;
    private final ImportFileStorage fileStorage;
    private final ImportLock importLock;

    @Async(AsyncConfig.IMPORT_EXECUTOR)
    public void run(UUID jobId, Path file) {
        try {
            statusService.markRunning(jobId);
            // the importer marks the job COMPLETED in its own (import) transaction
            long rows = importer.importFile(jobId, file);
            log.info("Import {} completed: {} rows", jobId, rows);
        } catch (ImportFailedException ex) {
            log.warn("Import {} failed and was rolled back: {}", jobId, ex.getMessage());
            statusService.markFailed(jobId, ex.getProcessedRows(), ex.getMessage());
        } catch (RuntimeException ex) {
            log.error("Import {} failed unexpectedly and was rolled back", jobId, ex);
            statusService.markFailed(jobId, 0, "Unexpected error: " + ex.getMessage());
        } finally {
            fileStorage.delete(file);
            importLock.release();
        }
    }
}
