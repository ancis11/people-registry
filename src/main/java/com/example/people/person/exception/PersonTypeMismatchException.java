package com.example.people.person.exception;

import com.example.people.common.error.BadRequestException;

public class PersonTypeMismatchException extends BadRequestException {

    public PersonTypeMismatchException(Long id, String actualType, String requestedType) {
        super("Person %d is of type %s, it cannot be edited as %s".formatted(id, actualType, requestedType));
    }
}
