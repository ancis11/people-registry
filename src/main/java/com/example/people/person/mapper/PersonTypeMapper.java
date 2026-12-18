package com.example.people.person.mapper;

import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.model.Person;

/**
 * Maps one person type between commands, entity and DTO.
 */
public interface PersonTypeMapper<E extends Person, C extends CreatePersonCommand, U extends UpdatePersonCommand, D extends PersonDto> {

    E toEntity(C command);

    void updateEntity(E entity, U command);

    D toDto(E entity);
}
