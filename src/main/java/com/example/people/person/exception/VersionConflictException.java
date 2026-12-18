package com.example.people.person.exception;

import com.example.people.common.error.ConflictException;

public class VersionConflictException extends ConflictException {

    public VersionConflictException(Long id, Long expectedVersion, Long actualVersion) {
        super(("Person %d was modified by another transaction (your version: %d, current version: %d). "
                + "Reload the data and try again.").formatted(id, expectedVersion, actualVersion));
    }
}
