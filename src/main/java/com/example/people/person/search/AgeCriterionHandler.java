package com.example.people.person.search;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

/**
 * {@code ?ageFrom=20&ageTo=30} (inclusive, in full years), translated into a range on {@code birthDate}
 * so the query can use the birth date index.
 */
@Component
@RequiredArgsConstructor
public class AgeCriterionHandler implements SearchCriterionHandler {

    private static final String AGE_FROM = "ageFrom";
    private static final String AGE_TO = "ageTo";

    private final Clock clock;

    @Override
    public Set<String> keys() {
        return Set.of(AGE_FROM, AGE_TO);
    }

    @Override
    public SearchCondition parse(String key, String value) {
        int age = parseAge(key, value);
        LocalDate today = LocalDate.now(clock);
        if (AGE_FROM.equals(key)) {
            LocalDate latestBirthDate = today.minusYears(age);
            return (root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("birthDate"), latestBirthDate);
        }
        LocalDate earliestBirthDate = today.minusYears(age + 1L).plusDays(1);
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("birthDate"), earliestBirthDate);
    }

    private static int parseAge(String key, String value) {
        try {
            int age = Integer.parseInt(value.trim());
            if (age >= 0 && age <= 200) {
                return age;
            }
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw new InvalidSearchCriteriaException(
                "Invalid value '%s' for criterion '%s': expected a non-negative number of years".formatted(value, key));
    }
}
