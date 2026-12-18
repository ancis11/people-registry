package com.example.people.person.mapper;

import com.example.people.person.command.PersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.model.Person;
import com.example.people.person.strategy.PersonTypeNames;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;

/**
 * Maps the fields common to all person types; type specific mappers delegate to it.
 */
@Component
@RequiredArgsConstructor
public class PersonBaseMapper {

    private final Clock clock;

    public void applyCommon(Person person, PersonCommand command) {
        person.setFirstName(command.getFirstName().trim());
        person.setLastName(command.getLastName().trim());
        person.setPesel(command.getPesel());
        person.setHeight(command.getHeight());
        person.setWeight(command.getWeight());
        person.setEmail(command.getEmail().trim());
    }

    @SuppressWarnings("unchecked")
    public <D extends PersonDto> D fillCommon(D dto, Person person) {
        dto.setId(person.getId());
        dto.setType(PersonTypeNames.of((Class<? extends Person>) Hibernate.getClass(person)));
        dto.setVersion(person.getVersion());
        dto.setFirstName(person.getFirstName());
        dto.setLastName(person.getLastName());
        dto.setPesel(person.getPesel());
        dto.setBirthDate(person.getBirthDate());
        dto.setAge(Period.between(person.getBirthDate(), LocalDate.now(clock)).getYears());
        dto.setGender(person.getGender());
        dto.setHeight(person.getHeight());
        dto.setWeight(person.getWeight());
        dto.setEmail(person.getEmail());
        return dto;
    }
}
