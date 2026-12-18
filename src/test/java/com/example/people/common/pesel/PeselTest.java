package com.example.people.common.pesel;

import com.example.people.person.model.Gender;
import com.example.people.support.TestPesels;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PeselTest {

    @Test
    void validatesChecksumAndDate() {
        assertThat(Pesel.isValid("44051401359")).isTrue();
        assertThat(Pesel.isValid("44051401358")).isFalse();
        assertThat(Pesel.isValid("4405140135")).isFalse();
        assertThat(Pesel.isValid("4405140135a")).isFalse();
        assertThat(Pesel.isValid(null)).isFalse();
    }

    @Test
    void derivesBirthDateAndGenderForEveryCentury() {
        for (LocalDate date : new LocalDate[]{LocalDate.of(1899, 12, 31), LocalDate.of(1944, 5, 14),
                LocalDate.of(2004, 2, 29), LocalDate.of(2150, 1, 1)}) {
            String female = TestPesels.of(date, Gender.FEMALE);
            String male = TestPesels.of(date, Gender.MALE);

            assertThat(Pesel.isValid(female)).isTrue();
            assertThat(Pesel.birthDate(female)).isEqualTo(date);
            assertThat(Pesel.gender(female)).isEqualTo(Gender.FEMALE);
            assertThat(Pesel.gender(male)).isEqualTo(Gender.MALE);
        }
        assertThat(Pesel.birthDate("44051401359")).isEqualTo(LocalDate.of(1944, 5, 14));
        assertThat(Pesel.gender("44051401359")).isEqualTo(Gender.MALE);
    }
}
