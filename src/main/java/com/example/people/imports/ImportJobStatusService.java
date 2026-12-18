package com.example.people.imports;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Writes the import status in its own transactions ({@code REQUIRES_NEW}), so the status is visible
 * immediately and survives a rollback of the (single, all-or-nothing) import transaction.
 */
@Service
@RequiredArgsConstructor
public class ImportJobStatusService {

    private static final int MAX_ERROR_LENGTH = 2000;

    private final ImportJobRepository repository;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRunning(UUID jobId) {
        repository.markStarted(jobId, ImportStatus.RUNNING, now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveProgress(UUID jobId, long processedRows, int percent) {
        repository.updateProgress(jobId, processedRows, percent);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(UUID jobId, long processedRows) {
        repository.markCompleted(jobId, ImportStatus.COMPLETED, now(), processedRows);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID jobId, long processedRows, String error) {
        repository.markFailed(jobId, ImportStatus.FAILED, now(), processedRows, truncate(error));
    }

    @Transactional
    public int failUnfinished(String reason) {
        return repository.failUnfinished(ImportStatus.FAILED, List.of(ImportStatus.PENDING, ImportStatus.RUNNING),
                now(), reason);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static String truncate(String error) {
        if (error == null || error.length() <= MAX_ERROR_LENGTH) {
            return error;
        }
        return error.substring(0, MAX_ERROR_LENGTH);
    }
}
