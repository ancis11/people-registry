package com.example.people.types.student;

import com.example.people.person.model.Person;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "students")
@DiscriminatorValue("STUDENT")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
public class Student extends Person {

    @Column(nullable = false, length = 200)
    private String universityName;

    @Column(nullable = false)
    private Integer yearOfStudy;

    @Column(nullable = false, length = 200)
    private String fieldOfStudy;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal scholarship;
}
