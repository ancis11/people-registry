package com.example.people.types.student;

import com.example.people.person.dto.PersonDto;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class StudentDto extends PersonDto {

    private String universityName;
    private Integer yearOfStudy;
    private String fieldOfStudy;
    private BigDecimal scholarship;
}
