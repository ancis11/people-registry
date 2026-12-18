package com.example.people.imports;

import com.example.people.imports.ImportExceptions.CsvRowException;
import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.model.Person;
import com.example.people.person.strategy.PersonTypeRegistry;
import com.example.people.person.strategy.PersonTypeStrategy;
import com.fasterxml.jackson.databind.JsonMappingException.Reference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Turns one CSV row into a person using the type's strategy, with the same commands and validation
 * as the REST create endpoint. Row layout:
 * {@code TYPE,firstName,lastName,pesel,height,weight,email,<strategy.csvColumns()...>}.
 */
@Component
@RequiredArgsConstructor
public class CsvPersonRowMapper {

    static final List<String> COMMON_COLUMNS = List.of("firstName", "lastName", "pesel", "height", "weight", "email");

    private final PersonTypeRegistry typeRegistry;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public Person map(CSVRecord record) {
        PersonTypeStrategy<?, ?, ?, ?> strategy = typeRegistry.getByType(record.get(0));
        List<String> columns = new ArrayList<>(COMMON_COLUMNS);
        columns.addAll(strategy.csvColumns());

        if (record.size() != columns.size() + 1) {
            throw new CsvRowException("Type %s expects %d columns (TYPE,%s) but the row has %d"
                    .formatted(strategy.type(), columns.size() + 1, String.join(",", columns), record.size()));
        }

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("type", strategy.type());
        for (int i = 0; i < columns.size(); i++) {
            String value = record.get(i + 1);
            values.put(columns.get(i), value == null || value.isBlank() ? null : value.trim());
        }

        CreatePersonCommand command = toCommand(values, strategy.createCommandClass());
        Set<ConstraintViolation<CreatePersonCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new CsvRowException(violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; ")));
        }
        return typeRegistry.create(command);
    }

    private CreatePersonCommand toCommand(Map<String, Object> values, Class<? extends CreatePersonCommand> commandClass) {
        try {
            return objectMapper.convertValue(values, commandClass);
        } catch (IllegalArgumentException ex) {
            if (ex.getCause() instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
                String field = mismatch.getPath().stream()
                        .map(Reference::getFieldName)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining("."));
                throw new CsvRowException("Invalid value '%s' for column %s".formatted(values.get(field), field));
            }
            throw new CsvRowException("Invalid row: " + ex.getMessage());
        }
    }
}
