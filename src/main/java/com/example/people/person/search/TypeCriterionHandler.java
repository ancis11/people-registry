package com.example.people.person.search;

import com.example.people.person.model.Person;
import com.example.people.person.strategy.PersonTypeRegistry;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * {@code ?type=STUDENT} or {@code ?type=STUDENT,EMPLOYEE} (case-insensitive).
 */
@Component
@RequiredArgsConstructor
public class TypeCriterionHandler implements SearchCriterionHandler {

    private final PersonTypeRegistry typeRegistry;

    @Override
    public Set<String> keys() {
        return Set.of("type");
    }

    @Override
    public SearchCondition parse(String key, String value) {
        List<Class<? extends Person>> entityClasses = Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .<Class<? extends Person>>map(type -> typeRegistry.getByType(type).entityClass())
                .toList();
        return (root, query, cb) -> cb.or(entityClasses.stream()
                .map(entityClass -> cb.equal(root.type(), entityClass))
                .toArray(Predicate[]::new));
    }
}
