package com.example.people.imports;

import java.util.UUID;

/**
 * Watches the progress of one import and persists it every {@code stepPercent} percent of the file.
 * Progress is measured in bytes read, so the file never has to be scanned twice to count rows.
 * It never reports 100% by itself: 100% comes with the COMPLETED status, written in the import transaction.
 */
public class ImportProgressTracker {

    private static final int MAX_PERCENT_BEFORE_COMMIT = 99;

    private final UUID jobId;
    private final long totalBytes;
    private final int stepPercent;
    private final ImportJobStatusService statusService;

    private int lastSavedPercent;

    public ImportProgressTracker(UUID jobId, long totalBytes, int stepPercent, ImportJobStatusService statusService) {
        this.jobId = jobId;
        this.totalBytes = totalBytes;
        this.stepPercent = stepPercent;
        this.statusService = statusService;
    }

    public void onRowProcessed(long processedRows, long bytesRead) {
        int percent = percentOf(bytesRead);
        if (percent - lastSavedPercent >= stepPercent) {
            statusService.saveProgress(jobId, processedRows, percent);
            lastSavedPercent = percent;
        }
    }

    private int percentOf(long bytesRead) {
        if (totalBytes <= 0) {
            return 0;
        }
        return (int) Math.min(MAX_PERCENT_BEFORE_COMMIT, bytesRead * 100 / totalBytes);
    }
}
