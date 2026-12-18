package com.example.people.person.command;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

/**
 * Polymorphic update command. {@code version} is the version the client has read;
 * if the stored entity has a different version the update is rejected.
 */
@Getter
@Setter
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
public abstract class UpdatePersonCommand extends PersonCommand {

    @NotNull
    @PositiveOrZero
    private Long version;
}
