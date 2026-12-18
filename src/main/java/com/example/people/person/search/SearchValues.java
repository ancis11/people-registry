package com.example.people.person.search;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;

/**
 * Decides how an attribute of a given Java type is searched and parses raw request values.
 */
final class SearchValues {

    enum Kind {
        /** "contains, ignore case" */
        TEXT,
        /** exact match (enums, booleans) */
        EXACT,
        /** inclusive range {@code <from, to>} (numbers, dates) */
        RANGE
    }

    private static final Set<Class<?>> RANGE_TYPES = Set.of(
            Integer.class, int.class, Long.class, long.class, Short.class, short.class,
            Double.class, double.class, Float.class, float.class, BigDecimal.class, BigInteger.class,
            LocalDate.class, LocalDateTime.class);

    private SearchValues() {
    }

    static Kind kindOf(Class<?> type) {
        if (type == String.class) {
            return Kind.TEXT;
        }
        if (type.isEnum() || type == Boolean.class || type == boolean.class) {
            return Kind.EXACT;
        }
        if (RANGE_TYPES.contains(type)) {
            return Kind.RANGE;
        }
        return null;
    }

    static Object parse(String key, String raw, Class<?> type) {
        String value = raw.trim();
        try {
            if (type == String.class) {
                return value;
            }
            if (type == Integer.class || type == int.class) {
                return Integer.valueOf(value);
            }
            if (type == Long.class || type == long.class) {
                return Long.valueOf(value);
            }
            if (type == Short.class || type == short.class) {
                return Short.valueOf(value);
            }
            if (type == Double.class || type == double.class) {
                return Double.valueOf(value);
            }
            if (type == Float.class || type == float.class) {
                return Float.valueOf(value);
            }
            if (type == BigDecimal.class) {
                return new BigDecimal(value);
            }
            if (type == BigInteger.class) {
                return new BigInteger(value);
            }
            if (type == LocalDate.class) {
                return LocalDate.parse(value);
            }
            if (type == LocalDateTime.class) {
                return LocalDateTime.parse(value);
            }
            if (type == Boolean.class || type == boolean.class) {
                if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                    throw new IllegalArgumentException(value);
                }
                return Boolean.valueOf(value);
            }
            if (type.isEnum()) {
                return Arrays.stream(type.getEnumConstants())
                        .filter(constant -> ((Enum<?>) constant).name().equalsIgnoreCase(value))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(value));
            }
        } catch (RuntimeException ex) {
            throw new InvalidSearchCriteriaException("Invalid value '%s' for criterion '%s': expected %s"
                    .formatted(raw, key, describe(type)));
        }
        throw new InvalidSearchCriteriaException("Criterion '%s' is not searchable".formatted(key));
    }

    private static String describe(Class<?> type) {
        if (type.isEnum()) {
            return "one of " + Arrays.toString(type.getEnumConstants());
        }
        if (type == LocalDate.class) {
            return "a date in format yyyy-MM-dd";
        }
        if (type == LocalDateTime.class) {
            return "a date-time in format yyyy-MM-ddTHH:mm:ss";
        }
        if (type == Boolean.class || type == boolean.class) {
            return "true or false";
        }
        return "a number";
    }
}
