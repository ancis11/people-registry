package com.example.people.person.dto;

import com.example.people.person.model.Gender;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public abstract class PersonDto {

    private Long id;
    private String type;
    private Long version;
    private String firstName;
    private String lastName;
    private String pesel;
    private LocalDate birthDate;
    private int age;
    private Gender gender;
    private Double height;
    private Double weight;
    private String email;
}
