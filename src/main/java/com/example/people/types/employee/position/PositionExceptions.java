package com.example.people.types.employee.position;

import com.example.people.common.error.BadRequestException;
import com.example.people.common.error.ConflictException;
import com.example.people.common.error.NotFoundException;

import java.time.LocalDate;

final class PositionExceptions {

    private PositionExceptions() {
    }

    static class EmployeeNotFoundException extends NotFoundException {
        EmployeeNotFoundException(Long employeeId) {
            super("Employee with id %d not found".formatted(employeeId));
        }
    }

    static class PositionNotFoundException extends NotFoundException {
        PositionNotFoundException(Long employeeId, Long positionId) {
            super("Position %d of employee %d not found".formatted(positionId, employeeId));
        }
    }

    static class PositionOverlapException extends ConflictException {
        PositionOverlapException(Long employeeId, LocalDate startDate, LocalDate endDate) {
            super("Position period <%s, %s> overlaps an existing position of employee %d"
                    .formatted(startDate, endDate == null ? "open" : endDate, employeeId));
        }
    }

    static class PositionBeforeEmploymentException extends BadRequestException {
        PositionBeforeEmploymentException(LocalDate startDate, LocalDate employmentStartDate) {
            super("Position cannot start (%s) before the employment start date (%s)"
                    .formatted(startDate, employmentStartDate));
        }
    }
}
