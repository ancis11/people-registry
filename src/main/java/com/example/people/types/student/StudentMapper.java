package com.example.people.types.student;

import com.example.people.person.mapper.PersonBaseMapper;
import com.example.people.person.mapper.PersonTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StudentMapper implements PersonTypeMapper<Student, CreateStudentCommand, UpdateStudentCommand, StudentDto> {

    private final PersonBaseMapper baseMapper;

    @Override
    public Student toEntity(CreateStudentCommand command) {
        Student student = new Student();
        baseMapper.applyCommon(student, command);
        applyStudentData(student, command);
        return student;
    }

    @Override
    public void updateEntity(Student student, UpdateStudentCommand command) {
        baseMapper.applyCommon(student, command);
        applyStudentData(student, command);
    }

    @Override
    public StudentDto toDto(Student student) {
        StudentDto dto = baseMapper.fillCommon(new StudentDto(), student);
        dto.setUniversityName(student.getUniversityName());
        dto.setYearOfStudy(student.getYearOfStudy());
        dto.setFieldOfStudy(student.getFieldOfStudy());
        dto.setScholarship(student.getScholarship());
        return dto;
    }

    private static void applyStudentData(Student student, StudentData data) {
        student.setUniversityName(data.getUniversityName().trim());
        student.setYearOfStudy(data.getYearOfStudy());
        student.setFieldOfStudy(data.getFieldOfStudy().trim());
        student.setScholarship(data.getScholarship());
    }
}
