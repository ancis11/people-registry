package com.example.people.types.employee;

import com.example.people.person.command.CreatePersonCommand;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CreateEmployeeCommand extends CreatePersonCommand implements EmployeeData {

    @NotNull
    @PastOrPresent
    private LocalDate employmentStartDate;

    @NotBlank
    @Size(max = 150)
    private String currentPosition;

    @NotNull
    @Positive
    @Digits(integer = 13, fraction = 2)
    private BigDecimal currentSalary;
}
