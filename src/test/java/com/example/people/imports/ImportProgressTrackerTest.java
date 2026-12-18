package com.example.people.imports;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ImportProgressTrackerTest {

    private final UUID jobId = UUID.randomUUID();
    private final ImportJobStatusService statusService = mock(ImportJobStatusService.class);

    @Test
    void savesProgressOnlyEveryStepPercent() {
        ImportProgressTracker tracker = new ImportProgressTracker(jobId, 1_000, 10, statusService);

        tracker.onRowProcessed(1, 50);    // 5%: below the first step
        tracker.onRowProcessed(2, 100);   // 10%
        tracker.onRowProcessed(3, 150);   // 15%: less than a step since 10%
        tracker.onRowProcessed(4, 250);   // 25%
        tracker.onRowProcessed(5, 290);   // 29%: still less than a step since 25%

        var order = inOrder(statusService);
        order.verify(statusService).saveProgress(jobId, 2, 10);
        order.verify(statusService).saveProgress(jobId, 4, 25);
        order.verifyNoMoreInteractions();
    }

    @Test
    void neverReportsCompletionBeforeTheCommit() {
        ImportProgressTracker tracker = new ImportProgressTracker(jobId, 1_000, 5, statusService);

        tracker.onRowProcessed(10, 1_000);

        verify(statusService).saveProgress(jobId, 10, 99);
        verify(statusService, never()).saveProgress(eq(jobId), anyLong(), eq(100));
    }

    @Test
    void ignoresAnEmptyFile() {
        ImportProgressTracker tracker = new ImportProgressTracker(jobId, 0, 5, statusService);

        tracker.onRowProcessed(1, 10);

        verifyNoInteractions(statusService);
    }

    @Test
    void writesNothingWhileNoRowIsRead() {
        new ImportProgressTracker(jobId, 1_000, 5, statusService);

        verify(statusService, never()).saveProgress(eq(jobId), anyLong(), anyInt());
    }
}
