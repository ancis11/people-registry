package com.example.people.types.employee.position;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PositionDto(Long id, Long employeeId, String name, BigDecimal salary, LocalDate startDate, LocalDate endDate) {

    public static PositionDto from(Position position) {
        return new PositionDto(position.getId(), position.getEmployee().getId(), position.getName(),
                position.getSalary(), position.getStartDate(), position.getEndDate());
    }
}
