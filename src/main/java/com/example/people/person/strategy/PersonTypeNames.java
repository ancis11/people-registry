package com.example.people.person.strategy;

import com.example.people.person.model.Person;
import jakarta.persistence.DiscriminatorValue;

/**
 * The public name of a person type is the entity's {@link DiscriminatorValue}: a single source of truth
 * used by the database, the JSON API ({@code "type"}) and the CSV import (first column).
 */
public final class PersonTypeNames {

    private PersonTypeNames() {
    }

    public static String of(Class<? extends Person> entityClass) {
        DiscriminatorValue discriminator = entityClass.getAnnotation(DiscriminatorValue.class);
        if (discriminator == null) {
            throw new IllegalStateException(entityClass.getName() + " must declare @DiscriminatorValue");
        }
        return discriminator.value();
    }
}
