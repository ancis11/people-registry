package com.example.people.imports;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

/**
 * @param batchSize           rows persisted before the persistence context is flushed and cleared
 * @param progressStepPercent progress is written every this many percent of the file
 * @param workDir             where uploaded files wait for processing
 */
@Validated
@ConfigurationProperties(prefix = "app.import")
public record ImportProperties(
        @Min(1) int batchSize,
        @Min(1) @Max(100) int progressStepPercent,
        @NotNull Path workDir) {
}
