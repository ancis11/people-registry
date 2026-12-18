package com.example.people.types.retiree;

import com.example.people.person.dto.PersonDto;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class RetireeDto extends PersonDto {

    private BigDecimal pension;
    private Integer yearsWorked;
}
