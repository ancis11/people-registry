package com.example.people.support;

import com.example.people.person.model.Gender;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generates unique, valid PESEL numbers for tests.
 */
public final class TestPesels {

    private static final int[] WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestPesels() {
    }

    public static String of(LocalDate birthDate, Gender gender) {
        int year = birthDate.getYear();
        int monthOffset = switch (year / 100) {
            case 18 -> 80;
            case 19 -> 0;
            case 20 -> 20;
            case 21 -> 40;
            case 22 -> 60;
            default -> throw new IllegalArgumentException("Year out of PESEL range: " + year);
        };
        int n = COUNTER.getAndIncrement();
        int serial = (n / 5) % 1000;
        int genderDigit = (n % 5) * 2 + (gender == Gender.MALE ? 1 : 0);
        String base = "%02d%02d%02d%03d%d".formatted(year % 100, birthDate.getMonthValue() + monthOffset,
                birthDate.getDayOfMonth(), serial, genderDigit);
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += (base.charAt(i) - '0') * WEIGHTS[i];
        }
        return base + (10 - sum % 10) % 10;
    }
}
