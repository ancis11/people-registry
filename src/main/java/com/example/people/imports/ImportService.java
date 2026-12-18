package com.example.people.imports;

import com.example.people.common.error.BadRequestException;
import com.example.people.imports.ImportExceptions.ImportAlreadyRunningException;
import com.example.people.imports.ImportExceptions.ImportJobNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ImportService {

    private final ImportJobRepository jobRepository;
    private final ImportJobStatusService statusService;
    private final ImportJobRunner jobRunner;
    private final ImportFileStorage fileStorage;
    private final ImportLock importLock;
    private final Clock clock;

    /**
     * Registers the job and starts it in the background; returns immediately with status PENDING.
     */
    public ImportJobDto submit(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("The uploaded file is empty");
        }
        if (!importLock.tryAcquire()) {
            throw new ImportAlreadyRunningException();
        }

        Path storedFile = null;
        ImportJob job = null;
        try {
            storedFile = fileStorage.store(file);
            job = jobRepository.save(ImportJob.pending(file.getOriginalFilename(), LocalDateTime.now(clock)));
            jobRunner.run(job.getId(), storedFile);
            return ImportJobDto.from(job);
        } catch (IOException | RuntimeException ex) {
            // the job never started: release everything taken above
            if (job != null) {
                statusService.markFailed(job.getId(), 0, "Could not start the import: " + ex.getMessage());
            }
            fileStorage.delete(storedFile);
            importLock.release();
            if (ex instanceof IOException ioException) {
                throw new UncheckedIOException("Could not store the uploaded file", ioException);
            }
            throw (RuntimeException) ex;
        }
    }

    @Transactional(readOnly = true)
    public ImportJobDto get(UUID id) {
        return jobRepository.findById(id)
                .map(ImportJobDto::from)
                .orElseThrow(() -> new ImportJobNotFoundException(id));
    }
}
