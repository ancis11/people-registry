package com.example.people.person.search;

import com.example.people.person.model.Person;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Turns request criteria into a JPA {@link Specification}. All values are parsed and validated up front,
 * so an invalid criterion is reported as 400 before any query is executed.
 */
@Component
public class PersonSpecificationFactory {

    private final Map<String, SearchCriterionHandler> customHandlers = new HashMap<>();
    private final AttributeCriterionHandler attributeHandler;

    public PersonSpecificationFactory(List<SearchCriterionHandler> handlers, AttributeCriterionHandler attributeHandler) {
        this.attributeHandler = attributeHandler;
        for (SearchCriterionHandler handler : handlers) {
            for (String key : handler.keys()) {
                SearchCriterionHandler previous = customHandlers.putIfAbsent(key, handler);
                if (previous != null) {
                    throw new IllegalStateException("Search criterion '%s' is handled by both %s and %s"
                            .formatted(key, previous.getClass().getName(), handler.getClass().getName()));
                }
            }
        }
    }

    public Specification<Person> create(Map<String, String> criteria) {
        List<SearchCondition> conditions = new ArrayList<>();
        criteria.forEach((key, value) -> {
            if (value == null || value.isBlank()) {
                return;
            }
            conditions.add(parse(key, value.trim()));
        });
        return (root, query, cb) -> cb.and(conditions.stream()
                .map(condition -> condition.toPredicate(root, query, cb))
                .toArray(Predicate[]::new));
    }

    public Set<String> availableCriteria() {
        Set<String> keys = new TreeSet<>(attributeHandler.keys());
        keys.addAll(customHandlers.keySet());
        return keys;
    }

    private SearchCondition parse(String key, String value) {
        SearchCriterionHandler custom = customHandlers.get(key);
        if (custom != null) {
            return custom.parse(key, value);
        }
        if (attributeHandler.supports(key)) {
            return attributeHandler.parse(key, value);
        }
        throw new InvalidSearchCriteriaException("Unknown search criterion '%s'. Available criteria: %s"
                .formatted(key, availableCriteria()));
    }
}
