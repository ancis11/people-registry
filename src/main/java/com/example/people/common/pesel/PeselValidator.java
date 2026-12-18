package com.example.people.common.pesel;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PeselValidator implements ConstraintValidator<ValidPesel, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || Pesel.isValid(value);
    }
}
