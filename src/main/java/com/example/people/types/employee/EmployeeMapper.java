package com.example.people.types.employee;

import com.example.people.person.mapper.PersonBaseMapper;
import com.example.people.person.mapper.PersonTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmployeeMapper implements PersonTypeMapper<Employee, CreateEmployeeCommand, UpdateEmployeeCommand, EmployeeDto> {

    private final PersonBaseMapper baseMapper;

    @Override
    public Employee toEntity(CreateEmployeeCommand command) {
        Employee employee = new Employee();
        baseMapper.applyCommon(employee, command);
        applyEmployeeData(employee, command);
        return employee;
    }

    @Override
    public void updateEntity(Employee employee, UpdateEmployeeCommand command) {
        baseMapper.applyCommon(employee, command);
        applyEmployeeData(employee, command);
    }

    @Override
    public EmployeeDto toDto(Employee employee) {
        EmployeeDto dto = baseMapper.fillCommon(new EmployeeDto(), employee);
        dto.setEmploymentStartDate(employee.getEmploymentStartDate());
        dto.setCurrentPosition(employee.getCurrentPosition());
        dto.setCurrentSalary(employee.getCurrentSalary());
        dto.setProfessionCount(employee.getProfessionCount());
        return dto;
    }

    private static void applyEmployeeData(Employee employee, EmployeeData data) {
        employee.setEmploymentStartDate(data.getEmploymentStartDate());
        employee.setCurrentPosition(data.getCurrentPosition().trim());
        employee.setCurrentSalary(data.getCurrentSalary());
    }
}
