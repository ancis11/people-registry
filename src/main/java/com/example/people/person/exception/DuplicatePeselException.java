package com.example.people.person.exception;

import com.example.people.common.error.ConflictException;

public class DuplicatePeselException extends ConflictException {

    public DuplicatePeselException(String pesel) {
        super("Person with PESEL %s already exists".formatted(pesel));
    }
}
