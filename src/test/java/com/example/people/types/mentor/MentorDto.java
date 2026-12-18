package com.example.people.types.mentor;

import com.example.people.person.dto.PersonDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MentorDto extends PersonDto {
    private String organization;
    private Integer menteeCount;
}
