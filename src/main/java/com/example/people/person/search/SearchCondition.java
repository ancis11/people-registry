package com.example.people.person.search;

import com.example.people.person.model.Person;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * One parsed and validated search criterion, ready to become a JPA predicate.
 */
@FunctionalInterface
public interface SearchCondition {

    Predicate toPredicate(Root<Person> root, CriteriaQuery<?> query, CriteriaBuilder cb);
}
