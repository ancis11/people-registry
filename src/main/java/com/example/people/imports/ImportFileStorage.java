package com.example.people.imports;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Moves the uploaded file to a work directory (streamed, never loaded into memory),
 * because the multipart temp file disappears when the HTTP request ends.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImportFileStorage {

    private final ImportProperties properties;

    public Path store(MultipartFile file) throws IOException {
        Path directory = properties.workDir().toAbsolutePath();
        Files.createDirectories(directory);
        Path target = directory.resolve(UUID.randomUUID() + ".csv");
        // transferTo(File) lets the servlet container MOVE its temp file (rename on the same disk)
        // instead of copying it; transferTo(Path) always streams a full copy (minutes for a 10 GB file)
        file.transferTo(target.toFile());
        return target;
    }

    public void delete(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("Could not delete import file {}", file, ex);
        }
    }
}
