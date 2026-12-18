package com.example.people.imports;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * An import interrupted by a shutdown was rolled back by the database; mark it as failed
 * so it does not stay RUNNING forever.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImportRecovery {

    private final ImportJobStatusService statusService;

    @EventListener(ApplicationReadyEvent.class)
    public void failInterruptedImports() {
        int interrupted = statusService.failUnfinished("Interrupted by an application restart; no rows were saved");
        if (interrupted > 0) {
            log.warn("Marked {} interrupted import(s) as FAILED", interrupted);
        }
    }
}
