package com.example.people.person.model;

import com.example.people.common.pesel.Pesel;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/**
 * Root of the person hierarchy. Every concrete type is a subclass with its own table (JOINED)
 * and a {@code @DiscriminatorValue} which is also the public type name used by the API and CSV import.
 */
@Entity
@Table(name = "persons")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "person_type", length = 50)
@Getter
@Setter
public abstract class Person {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "person_seq")
    @SequenceGenerator(name = "person_seq", sequenceName = "person_seq", allocationSize = 50)
    @Setter(AccessLevel.NONE)
    private Long id;

    /**
     * Optimistic locking: concurrent modifications are detected instead of silently overwritten.
     */
    @Version
    @Setter(AccessLevel.NONE)
    private Long version;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 11)
    @Setter(AccessLevel.NONE)
    private String pesel;

    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    @Setter(AccessLevel.NONE)
    private Gender gender;

    @Column(nullable = false)
    private Double height;

    @Column(nullable = false)
    private Double weight;

    @Column(nullable = false)
    private String email;

    /**
     * Birth date and gender are derived from PESEL, so they can never be inconsistent with it.
     */
    public void setPesel(String pesel) {
        this.pesel = pesel;
        this.birthDate = Pesel.birthDate(pesel);
        this.gender = Pesel.gender(pesel);
    }
}
