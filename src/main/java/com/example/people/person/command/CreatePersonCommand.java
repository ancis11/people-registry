package com.example.people.person.command;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Polymorphic create command. The {@code type} property selects the concrete subclass;
 * subclasses are registered at runtime from the person type strategies, so no annotation
 * here has to change when a new person type is added.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
public abstract class CreatePersonCommand extends PersonCommand {
}
