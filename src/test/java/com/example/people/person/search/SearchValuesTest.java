package com.example.people.person.search;

import com.example.people.person.model.Gender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchValuesTest {

    @Test
    void decidesHowEachJavaTypeIsSearched() {
        assertThat(SearchValues.kindOf(String.class)).isEqualTo(SearchValues.Kind.TEXT);
        assertThat(SearchValues.kindOf(Gender.class)).isEqualTo(SearchValues.Kind.EXACT);
        assertThat(SearchValues.kindOf(Boolean.class)).isEqualTo(SearchValues.Kind.EXACT);
        assertThat(SearchValues.kindOf(boolean.class)).isEqualTo(SearchValues.Kind.EXACT);
        Stream.of(int.class, Long.class, BigDecimal.class, LocalDate.class, LocalDateTime.class)
                .forEach(type -> assertThat(SearchValues.kindOf(type)).as(type.getName()).isEqualTo(SearchValues.Kind.RANGE));
        assertThat(SearchValues.kindOf(UUID.class)).as("not searchable").isNull();
    }

    static Stream<Arguments> validValues() {
        return Stream.of(
                Arguments.of(String.class, " kow ", "kow"),
                Arguments.of(Integer.class, "42", 42),
                Arguments.of(int.class, " 7 ", 7),
                Arguments.of(Long.class, "9000000000", 9_000_000_000L),
                Arguments.of(long.class, "1", 1L),
                Arguments.of(Short.class, "12", (short) 12),
                Arguments.of(short.class, "3", (short) 3),
                Arguments.of(Double.class, "70.5", 70.5),
                Arguments.of(double.class, "1", 1.0),
                Arguments.of(Float.class, "1.5", 1.5f),
                Arguments.of(float.class, "2", 2.0f),
                Arguments.of(BigDecimal.class, "1200.50", new BigDecimal("1200.50")),
                Arguments.of(BigInteger.class, "123456789012345678901", new BigInteger("123456789012345678901")),
                Arguments.of(LocalDate.class, "2020-02-29", LocalDate.of(2020, 2, 29)),
                Arguments.of(LocalDateTime.class, "2020-02-29T10:15:30", LocalDateTime.of(2020, 2, 29, 10, 15, 30)),
                Arguments.of(Boolean.class, "TRUE", true),
                Arguments.of(boolean.class, "false", false),
                Arguments.of(Gender.class, "female", Gender.FEMALE));
    }

    @ParameterizedTest(name = "{0} from \"{1}\"")
    @MethodSource("validValues")
    void parsesEverySupportedType(Class<?> type, String raw, Object expected) {
        assertThat(SearchValues.parse("criterion", raw, type)).isEqualTo(expected);
    }

    static Stream<Arguments> invalidValues() {
        return Stream.of(
                Arguments.of(Integer.class, "2.5", "a number"),
                Arguments.of(BigDecimal.class, "lots", "a number"),
                Arguments.of(LocalDate.class, "2021-02-29", "a date in format yyyy-MM-dd"),
                Arguments.of(LocalDateTime.class, "2021-01-01", "a date-time in format yyyy-MM-ddTHH:mm:ss"),
                Arguments.of(Boolean.class, "yes", "true or false"),
                Arguments.of(Gender.class, "OTHER", "one of [MALE, FEMALE]"));
    }

    @ParameterizedTest(name = "{0} from \"{1}\"")
    @MethodSource("invalidValues")
    void explainsWhatWasExpected(Class<?> type, String raw, String expected) {
        assertThatThrownBy(() -> SearchValues.parse("criterion", raw, type))
                .isInstanceOf(InvalidSearchCriteriaException.class)
                .hasMessageContaining("Invalid value '%s' for criterion 'criterion'".formatted(raw))
                .hasMessageContaining(expected);
    }

    @Test
    void rejectsTypesThatAreNotSearchable() {
        assertThatThrownBy(() -> SearchValues.parse("token", "abc", UUID.class))
                .isInstanceOf(InvalidSearchCriteriaException.class)
                .hasMessage("Criterion 'token' is not searchable");
    }
}
