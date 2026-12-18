package com.example.people.person.search;

import java.util.Set;

/**
 * Extension point for criteria that are not a plain entity attribute (e.g. {@code type}, {@code ageFrom}).
 * Plain attributes of every person type are handled automatically by {@link AttributeCriterionHandler};
 * a handler bean registered here takes precedence over it for the keys it declares.
 */
public interface SearchCriterionHandler {

    Set<String> keys();

    /**
     * @throws InvalidSearchCriteriaException when the value cannot be parsed
     */
    SearchCondition parse(String key, String value);
}
