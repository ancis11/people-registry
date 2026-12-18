package com.example.people.types.employee.position;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employees/{employeeId}/positions")
@RequiredArgsConstructor
public class PositionController {

    private final PositionService positionService;

    @GetMapping
    public List<PositionDto> list(@PathVariable Long employeeId) {
        return positionService.list(employeeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PositionDto assign(@PathVariable Long employeeId, @Valid @RequestBody AssignPositionCommand command) {
        return positionService.assign(employeeId, command);
    }

    @DeleteMapping("/{positionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long employeeId, @PathVariable Long positionId) {
        positionService.remove(employeeId, positionId);
    }
}
