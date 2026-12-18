package com.example.people.types.retiree;

import com.example.people.person.command.UpdatePersonCommand;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateRetireeCommand extends UpdatePersonCommand implements RetireeData {

    @NotNull
    @PositiveOrZero
    @Digits(integer = 13, fraction = 2)
    private BigDecimal pension;

    @NotNull
    @PositiveOrZero
    @Max(80)
    private Integer yearsWorked;
}
