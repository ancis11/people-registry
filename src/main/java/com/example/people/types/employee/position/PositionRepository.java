package com.example.people.types.employee.position;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PositionRepository extends JpaRepository<Position, Long> {

    /**
     * Two inclusive periods overlap when each one starts no later than the other one ends.
     * An open end ({@code null}) is treated as {@code openEnd} (far future).
     */
    @Query("""
            select count(p) from Position p
            where p.employee.id = :employeeId
              and p.startDate <= :endDate
              and coalesce(p.endDate, :openEnd) >= :startDate
            """)
    long countOverlapping(@Param("employeeId") Long employeeId,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate,
                          @Param("openEnd") LocalDate openEnd);

    List<Position> findByEmployeeIdOrderByStartDateAsc(Long employeeId);

    Optional<Position> findByIdAndEmployeeId(Long id, Long employeeId);
}
