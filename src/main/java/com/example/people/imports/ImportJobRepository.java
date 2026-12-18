package com.example.people.imports;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

/**
 * Status changes are single UPDATE statements: nothing has to be loaded to record progress.
 */
public interface ImportJobRepository extends JpaRepository<ImportJob, UUID> {

    @Modifying
    @Query("update ImportJob j set j.status = :status, j.startedAt = :startedAt where j.id = :id")
    int markStarted(@Param("id") UUID id, @Param("status") ImportStatus status, @Param("startedAt") LocalDateTime startedAt);

    @Modifying
    @Query("update ImportJob j set j.processedRows = :rows, j.progressPercent = :percent where j.id = :id")
    int updateProgress(@Param("id") UUID id, @Param("rows") long rows, @Param("percent") int percent);

    @Modifying
    @Query("""
            update ImportJob j
            set j.status = :status, j.finishedAt = :finishedAt, j.processedRows = :rows, j.progressPercent = 100
            where j.id = :id
            """)
    int markCompleted(@Param("id") UUID id, @Param("status") ImportStatus status,
                      @Param("finishedAt") LocalDateTime finishedAt, @Param("rows") long rows);

    @Modifying
    @Query("""
            update ImportJob j
            set j.status = :status, j.finishedAt = :finishedAt, j.processedRows = :rows, j.errorMessage = :error
            where j.id = :id
            """)
    int markFailed(@Param("id") UUID id, @Param("status") ImportStatus status,
                   @Param("finishedAt") LocalDateTime finishedAt, @Param("rows") long rows, @Param("error") String error);

    @Modifying
    @Query("""
            update ImportJob j
            set j.status = :failed, j.finishedAt = :finishedAt, j.errorMessage = :error
            where j.status in :unfinished
            """)
    int failUnfinished(@Param("failed") ImportStatus failed, @Param("unfinished") Collection<ImportStatus> unfinished,
                       @Param("finishedAt") LocalDateTime finishedAt, @Param("error") String error);
}
