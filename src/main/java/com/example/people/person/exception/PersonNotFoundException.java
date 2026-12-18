package com.example.people.person.exception;

import com.example.people.common.error.NotFoundException;

public class PersonNotFoundException extends NotFoundException {

    public PersonNotFoundException(Long id) {
        super("Person with id %d not found".formatted(id));
    }
}
