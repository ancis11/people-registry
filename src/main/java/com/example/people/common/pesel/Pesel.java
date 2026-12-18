package com.example.people.common.pesel;

import com.example.people.person.model.Gender;

import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Polish national identification number: validation and derived data (birth date, gender).
 */
public final class Pesel {

    private static final int LENGTH = 11;
    private static final int[] WEIGHTS = {1, 3, 7, 9, 1, 3, 7, 9, 1, 3};

    private Pesel() {
    }

    public static boolean isValid(String pesel) {
        if (pesel == null || pesel.length() != LENGTH) {
            return false;
        }
        for (int i = 0; i < LENGTH; i++) {
            if (!Character.isDigit(pesel.charAt(i))) {
                return false;
            }
        }
        if (checksum(pesel) != digit(pesel, 10)) {
            return false;
        }
        try {
            birthDate(pesel);
            return true;
        } catch (DateTimeException ex) {
            return false;
        }
    }

    public static LocalDate birthDate(String pesel) {
        int year = number(pesel, 0);
        int monthCode = number(pesel, 2);
        int day = number(pesel, 4);

        int century;
        int month;
        if (monthCode > 80) {
            century = 1800;
            month = monthCode - 80;
        } else if (monthCode > 60) {
            century = 2200;
            month = monthCode - 60;
        } else if (monthCode > 40) {
            century = 2100;
            month = monthCode - 40;
        } else if (monthCode > 20) {
            century = 2000;
            month = monthCode - 20;
        } else {
            century = 1900;
            month = monthCode;
        }
        return LocalDate.of(century + year, month, day);
    }

    public static Gender gender(String pesel) {
        return digit(pesel, 9) % 2 == 1 ? Gender.MALE : Gender.FEMALE;
    }

    private static int checksum(String pesel) {
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            sum += digit(pesel, i) * WEIGHTS[i];
        }
        return (10 - sum % 10) % 10;
    }

    private static int number(String pesel, int from) {
        return digit(pesel, from) * 10 + digit(pesel, from + 1);
    }

    private static int digit(String pesel, int index) {
        return pesel.charAt(index) - '0';
    }
}
