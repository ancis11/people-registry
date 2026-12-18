package com.example.people.person.strategy;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.model.Person;

import java.util.List;

/**
 * Everything the system needs to know about one person type. Adding a new type means adding
 * a new Spring bean implementing this interface (plus its entity, commands, DTO and mapper);
 * create, update, search and CSV import pick it up automatically.
 */
public interface PersonTypeStrategy<E extends Person, C extends CreatePersonCommand, U extends UpdatePersonCommand, D extends PersonDto> {

    /**
     * Public type name, e.g. {@code STUDENT}.
     */
    String type();

    Class<E> entityClass();

    Class<C> createCommandClass();

    Class<U> updateCommandClass();

    /**
     * Names (command property names) of the type specific CSV columns, in file order,
     * following the common columns {@code TYPE,firstName,lastName,pesel,height,weight,email}.
     */
    List<String> csvColumns();

    E create(C command);

    void update(E entity, U command);

    D toDto(E entity);
}
