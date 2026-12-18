package com.example.people.person.strategy;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.exception.PersonTypeMismatchException;
import com.example.people.person.exception.UnsupportedPersonTypeException;
import com.example.people.person.model.Person;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Collects all {@link PersonTypeStrategy} beans and dispatches to the right one,
 * by type name, entity class or command class. Nothing here knows any concrete type.
 */
@Component
public class PersonTypeRegistry {

    private final Map<String, PersonTypeStrategy<?, ?, ?, ?>> byType = new LinkedHashMap<>();
    private final Map<Class<?>, PersonTypeStrategy<?, ?, ?, ?>> byEntity = new HashMap<>();
    private final Map<Class<?>, PersonTypeStrategy<?, ?, ?, ?>> byCreateCommand = new HashMap<>();
    private final Map<Class<?>, PersonTypeStrategy<?, ?, ?, ?>> byUpdateCommand = new HashMap<>();

    public PersonTypeRegistry(List<PersonTypeStrategy<?, ?, ?, ?>> strategies) {
        for (PersonTypeStrategy<?, ?, ?, ?> strategy : strategies) {
            register(byType, normalize(strategy.type()), strategy);
            register(byEntity, strategy.entityClass(), strategy);
            register(byCreateCommand, strategy.createCommandClass(), strategy);
            register(byUpdateCommand, strategy.updateCommandClass(), strategy);
        }
    }

    public Collection<PersonTypeStrategy<?, ?, ?, ?>> all() {
        return Collections.unmodifiableCollection(byType.values());
    }

    public Set<String> supportedTypes() {
        Set<String> types = new TreeSet<>();
        byType.values().forEach(strategy -> types.add(strategy.type()));
        return types;
    }

    /**
     * Case-insensitive lookup by public type name.
     */
    public PersonTypeStrategy<?, ?, ?, ?> getByType(String type) {
        PersonTypeStrategy<?, ?, ?, ?> strategy = type == null ? null : byType.get(normalize(type));
        if (strategy == null) {
            throw new UnsupportedPersonTypeException(type, supportedTypes());
        }
        return strategy;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public Person create(CreatePersonCommand command) {
        PersonTypeStrategy strategy = require(byCreateCommand, command.getClass());
        return strategy.create(command);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void update(Person person, UpdatePersonCommand command) {
        PersonTypeStrategy strategy = require(byUpdateCommand, command.getClass());
        if (!strategy.entityClass().isInstance(person)) {
            throw new PersonTypeMismatchException(person.getId(), typeOf(person), strategy.type());
        }
        strategy.update(person, command);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public PersonDto toDto(Person person) {
        PersonTypeStrategy strategy = require(byEntity, Hibernate.getClass(person));
        return strategy.toDto(person);
    }

    public String typeOf(Person person) {
        return require(byEntity, Hibernate.getClass(person)).type();
    }

    private static <K> void register(Map<K, PersonTypeStrategy<?, ?, ?, ?>> map, K key, PersonTypeStrategy<?, ?, ?, ?> strategy) {
        PersonTypeStrategy<?, ?, ?, ?> previous = map.putIfAbsent(key, strategy);
        if (previous != null) {
            throw new IllegalStateException("Person type key '%s' is registered by both %s and %s"
                    .formatted(key, previous.getClass().getName(), strategy.getClass().getName()));
        }
    }

    private static PersonTypeStrategy<?, ?, ?, ?> require(Map<Class<?>, PersonTypeStrategy<?, ?, ?, ?>> map, Class<?> key) {
        PersonTypeStrategy<?, ?, ?, ?> strategy = map.get(key);
        if (strategy == null) {
            throw new IllegalStateException("No person type strategy registered for " + key.getName());
        }
        return strategy;
    }

    private static String normalize(String type) {
        return type.trim().toUpperCase(Locale.ROOT);
    }
}
