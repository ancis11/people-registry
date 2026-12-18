package com.example.people.types.student;

import com.example.people.person.strategy.AbstractPersonTypeStrategy;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StudentStrategy extends AbstractPersonTypeStrategy<Student, CreateStudentCommand, UpdateStudentCommand, StudentDto> {

    public StudentStrategy(StudentMapper mapper) {
        super(Student.class, CreateStudentCommand.class, UpdateStudentCommand.class, mapper,
                List.of("universityName", "yearOfStudy", "fieldOfStudy", "scholarship"));
    }
}
