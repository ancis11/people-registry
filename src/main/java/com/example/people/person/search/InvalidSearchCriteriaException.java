package com.example.people.person.search;

import com.example.people.common.error.BadRequestException;

public class InvalidSearchCriteriaException extends BadRequestException {

    public InvalidSearchCriteriaException(String message) {
        super(message);
    }
}
