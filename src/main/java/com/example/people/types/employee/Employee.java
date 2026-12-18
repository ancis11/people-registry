package com.example.people.types.employee;

import com.example.people.person.model.Person;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "employees")
@DiscriminatorValue("EMPLOYEE")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
public class Employee extends Person {

    @Column(nullable = false)
    private LocalDate employmentStartDate;

    @Column(nullable = false, length = 150)
    private String currentPosition;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal currentSalary;

    /**
     * Number of positions (professions) held, maintained together with the positions table.
     * Stored as a column so it can be returned in the DTO and searched by range without an N+1 query.
     */
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private int professionCount;

    public void incrementProfessionCount() {
        professionCount++;
    }

    public void decrementProfessionCount() {
        if (professionCount > 0) {
            professionCount--;
        }
    }
}
