package com.example.people.types.employee.position;

import com.example.people.types.employee.Employee;
import com.example.people.types.employee.EmployeeRepository;
import com.example.people.types.employee.position.PositionExceptions.EmployeeNotFoundException;
import com.example.people.types.employee.position.PositionExceptions.PositionBeforeEmploymentException;
import com.example.people.types.employee.position.PositionExceptions.PositionNotFoundException;
import com.example.people.types.employee.position.PositionExceptions.PositionOverlapException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PositionService {

    private static final LocalDate OPEN_END = LocalDate.of(9999, 12, 31);

    private final EmployeeRepository employeeRepository;
    private final PositionRepository positionRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<PositionDto> list(Long employeeId) {
        if (!employeeRepository.existsById(employeeId)) {
            throw new EmployeeNotFoundException(employeeId);
        }
        return positionRepository.findByEmployeeIdOrderByStartDateAsc(employeeId).stream()
                .map(PositionDto::from)
                .toList();
    }

    @Transactional
    public PositionDto assign(Long employeeId, AssignPositionCommand command) {
        // pessimistic lock: concurrent assignments for the same employee wait here,
        // so the overlap check below always sees every committed position
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        if (command.startDate().isBefore(employee.getEmploymentStartDate())) {
            throw new PositionBeforeEmploymentException(command.startDate(), employee.getEmploymentStartDate());
        }
        LocalDate endDate = command.endDate() == null ? OPEN_END : command.endDate();
        if (positionRepository.countOverlapping(employeeId, command.startDate(), endDate, OPEN_END) > 0) {
            throw new PositionOverlapException(employeeId, command.startDate(), command.endDate());
        }

        Position position = positionRepository.save(new Position(employee, command.name().trim(),
                command.salary(), command.startDate(), command.endDate()));

        employee.incrementProfessionCount();
        if (position.isActiveOn(LocalDate.now(clock))) {
            employee.setCurrentPosition(position.getName());
            employee.setCurrentSalary(position.getSalary());
        }
        return PositionDto.from(position);
    }

    @Transactional
    public void remove(Long employeeId, Long positionId) {
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        Position position = positionRepository.findByIdAndEmployeeId(positionId, employeeId)
                .orElseThrow(() -> new PositionNotFoundException(employeeId, positionId));
        positionRepository.delete(position);
        employee.decrementProfessionCount();
    }
}
