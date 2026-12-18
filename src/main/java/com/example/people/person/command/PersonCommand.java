package com.example.people.person.command;

import com.example.people.common.pesel.ValidPesel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Fields shared by every person type, for both create and update commands.
 */
@Getter
@Setter
public abstract class PersonCommand {

    @NotBlank
    @Size(max = 100)
    private String firstName;

    @NotBlank
    @Size(max = 100)
    private String lastName;

    @NotBlank
    @ValidPesel
    private String pesel;

    /**
     * Height in centimetres.
     */
    @NotNull
    @DecimalMin("40.0")
    @DecimalMax("260.0")
    private Double height;

    /**
     * Weight in kilograms.
     */
    @NotNull
    @DecimalMin("2.0")
    @DecimalMax("400.0")
    private Double weight;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;
}
