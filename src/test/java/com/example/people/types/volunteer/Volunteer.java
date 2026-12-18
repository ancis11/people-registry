package com.example.people.types.volunteer;

import com.example.people.person.model.Person;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Test-only person type. It exists to prove that a new type is supported by create, update,
 * search and CSV import by ADDING classes only (this package + one migration), without touching other code.
 */
@Entity
@Table(name = "volunteers")
@DiscriminatorValue("VOLUNTEER")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
public class Volunteer extends Person {

    @Column(nullable = false, length = 200)
    private String organization;

    @Column(nullable = false)
    private Integer hoursPerWeek;
}
