package com.example.people.types.employee.position;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @param endDate {@code null} for a position that is still held
 */
public record AssignPositionCommand(
        @NotBlank @Size(max = 150) String name,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal salary,
        @NotNull LocalDate startDate,
        LocalDate endDate) {

    @JsonIgnore
    @AssertTrue(message = "endDate must not be before startDate")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
