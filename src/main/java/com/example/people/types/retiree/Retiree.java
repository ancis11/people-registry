package com.example.people.types.retiree;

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
@Table(name = "retirees")
@DiscriminatorValue("RETIREE")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
public class Retiree extends Person {

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal pension;

    @Column(nullable = false)
    private Integer yearsWorked;
}
