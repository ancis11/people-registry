package com.example.people.types.student;

import com.example.people.person.command.UpdatePersonCommand;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateStudentCommand extends UpdatePersonCommand implements StudentData {

    @NotBlank
    @Size(max = 200)
    private String universityName;

    @NotNull
    @Min(1)
    @Max(10)
    private Integer yearOfStudy;

    @NotBlank
    @Size(max = 200)
    private String fieldOfStudy;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 13, fraction = 2)
    private BigDecimal scholarship;
}
