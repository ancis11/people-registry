package com.example.people.types.employee;

import com.example.people.person.strategy.AbstractPersonTypeStrategy;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EmployeeStrategy extends AbstractPersonTypeStrategy<Employee, CreateEmployeeCommand, UpdateEmployeeCommand, EmployeeDto> {

    public EmployeeStrategy(EmployeeMapper mapper) {
        super(Employee.class, CreateEmployeeCommand.class, UpdateEmployeeCommand.class, mapper,
                List.of("employmentStartDate", "currentPosition", "currentSalary"));
    }
}
