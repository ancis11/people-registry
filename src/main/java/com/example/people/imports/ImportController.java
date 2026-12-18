package com.example.people.imports;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.UUID;

@Tag(name = "Imports", description = "Asynchronous, all-or-nothing CSV import")
@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    /**
     * Accepts the CSV file and returns 202 immediately; the import runs asynchronously.
     */
    @Operation(summary = "Upload a CSV file", description = "Returns 202 at once; 409 when another import is running.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportJobDto> submit(@RequestPart("file") MultipartFile file) {
        ImportJobDto job = importService.submit(file);
        return ResponseEntity.accepted()
                .location(URI.create("/api/imports/" + job.id()))
                .body(job);
    }

    /**
     * Status, creation date, start date and number of processed rows of an import.
     */
    @Operation(summary = "Import status and progress")
    @GetMapping("/{id}")
    public ImportJobDto status(@PathVariable UUID id) {
        return importService.get(id);
    }
}
