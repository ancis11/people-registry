package com.example.people.types.mentor;

import com.example.people.person.model.Person;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Second test-only type. It shares the attribute name {@code organization} with VOLUNTEER, to check that
 * searching and sorting by an attribute declared by several types covers all of them.
 */
@Entity
@Table(name = "mentors")
@DiscriminatorValue("MENTOR")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
public class Mentor extends Person {

    @Column(nullable = false, length = 200)
    private String organization;

    @Column(nullable = false)
    private Integer menteeCount;
}
