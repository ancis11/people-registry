package com.example.people.types.volunteer;

import com.example.people.person.dto.PersonDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VolunteerDto extends PersonDto {

    private String organization;
    private Integer hoursPerWeek;
}
