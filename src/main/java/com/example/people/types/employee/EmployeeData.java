package com.example.people.types.employee;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface EmployeeData {

    LocalDate getEmploymentStartDate();

    String getCurrentPosition();

    BigDecimal getCurrentSalary();
}
