package com.example.people.person.strategy;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.mapper.PersonTypeMapper;
import com.example.people.person.model.Person;

import java.util.List;

/**
 * Convenience base: a concrete strategy only passes its classes, mapper and CSV columns.
 */
public abstract class AbstractPersonTypeStrategy<E extends Person, C extends CreatePersonCommand, U extends UpdatePersonCommand, D extends PersonDto>
        implements PersonTypeStrategy<E, C, U, D> {

    private final String type;
    private final Class<E> entityClass;
    private final Class<C> createCommandClass;
    private final Class<U> updateCommandClass;
    private final PersonTypeMapper<E, C, U, D> mapper;
    private final List<String> csvColumns;

    protected AbstractPersonTypeStrategy(Class<E> entityClass,
                                         Class<C> createCommandClass,
                                         Class<U> updateCommandClass,
                                         PersonTypeMapper<E, C, U, D> mapper,
                                         List<String> csvColumns) {
        this.type = PersonTypeNames.of(entityClass);
        this.entityClass = entityClass;
        this.createCommandClass = createCommandClass;
        this.updateCommandClass = updateCommandClass;
        this.mapper = mapper;
        this.csvColumns = List.copyOf(csvColumns);
    }

    @Override
    public String type() {
        return type;
    }

    @Override
    public Class<E> entityClass() {
        return entityClass;
    }

    @Override
    public Class<C> createCommandClass() {
        return createCommandClass;
    }

    @Override
    public Class<U> updateCommandClass() {
        return updateCommandClass;
    }

    @Override
    public List<String> csvColumns() {
        return csvColumns;
    }

    @Override
    public E create(C command) {
        return mapper.toEntity(command);
    }

    @Override
    public void update(E entity, U command) {
        mapper.updateEntity(entity, command);
    }

    @Override
    public D toDto(E entity) {
        return mapper.toDto(entity);
    }
}
