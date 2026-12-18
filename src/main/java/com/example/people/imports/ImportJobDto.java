package com.example.people.imports;

import java.time.LocalDateTime;
import java.util.UUID;

public record ImportJobDto(
        UUID id,
        ImportStatus status,
        String fileName,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        long processedRows,
        int progressPercent,
        String errorMessage) {

    public static ImportJobDto from(ImportJob job) {
        return new ImportJobDto(job.getId(), job.getStatus(), job.getFileName(), job.getCreatedAt(),
                job.getStartedAt(), job.getFinishedAt(), job.getProcessedRows(), job.getProgressPercent(),
                job.getErrorMessage());
    }
}
