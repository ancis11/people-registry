package com.example.people.person.exception;

import com.example.people.common.error.BadRequestException;

import java.util.Set;

public class UnsupportedPersonTypeException extends BadRequestException {

    public UnsupportedPersonTypeException(String type, Set<String> supportedTypes) {
        super("Unsupported person type '%s'. Supported types: %s".formatted(type, supportedTypes));
    }
}
