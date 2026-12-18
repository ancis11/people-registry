package com.example.people.person.repository;

import com.example.people.person.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PersonRepository extends JpaRepository<Person, Long>, JpaSpecificationExecutor<Person> {

    boolean existsByPesel(String pesel);

    boolean existsByPeselAndIdNot(String pesel, Long id);
}
