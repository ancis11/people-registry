package com.example.people.types.employee;

import com.example.people.person.dto.PersonDto;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class EmployeeDto extends PersonDto {

    private LocalDate employmentStartDate;
    private String currentPosition;
    private BigDecimal currentSalary;
    private int professionCount;
}
