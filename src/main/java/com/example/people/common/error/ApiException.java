package com.example.people.common.error;

import org.springframework.http.HttpStatus;

/**
 * Base class of all business exceptions. The HTTP status is part of the exception type,
 * so the global handler never has to know concrete exceptions.
 */
public abstract class ApiException extends RuntimeException {

    protected ApiException(String message) {
        super(message);
    }

    public abstract HttpStatus status();
}
