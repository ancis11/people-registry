package com.example.people.types.student;

import java.math.BigDecimal;

/**
 * Student specific data shared by the create and update commands.
 */
public interface StudentData {

    String getUniversityName();

    Integer getYearOfStudy();

    String getFieldOfStudy();

    BigDecimal getScholarship();
}
