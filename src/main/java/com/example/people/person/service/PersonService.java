package com.example.people.person.service;

import com.example.people.common.api.PageResponse;
import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.exception.DuplicatePeselException;
import com.example.people.person.exception.PersonNotFoundException;
import com.example.people.person.exception.VersionConflictException;
import com.example.people.person.model.Person;
import com.example.people.person.repository.PersonRepository;
import com.example.people.person.search.PersonSortFactory;
import com.example.people.person.search.PersonSpecificationFactory;
import com.example.people.person.strategy.PersonTypeRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;

/**
 * Type agnostic person use cases: every type specific step is delegated through {@link PersonTypeRegistry}.
 */
@Service
@RequiredArgsConstructor
public class PersonService {

    private final PersonRepository personRepository;
    private final PersonTypeRegistry typeRegistry;
    private final PersonSpecificationFactory specificationFactory;
    private final PersonSortFactory sortFactory;

    @Transactional(readOnly = true)
    public PageResponse<PersonDto> search(Map<String, String> criteria, Pageable pageable) {
        // the sort is applied by the specification: Spring Data alone cannot sort by a subtype's attribute
        Specification<Person> specification = specificationFactory.create(criteria).and(sortFactory.create(pageable.getSort()));
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponse.of(personRepository.findAll(specification, unsorted).map(typeRegistry::toDto));
    }

    @Transactional
    public PersonDto create(CreatePersonCommand command) {
        if (personRepository.existsByPesel(command.getPesel())) {
            throw new DuplicatePeselException(command.getPesel());
        }
        Person person = typeRegistry.create(command);
        // flush inside the method: a concurrent insert of the same PESEL surfaces as 409 via the unique constraint
        personRepository.saveAndFlush(person);
        return typeRegistry.toDto(person);
    }

    @Transactional
    public PersonDto update(Long id, UpdatePersonCommand command) {
        Person person = personRepository.findById(id).orElseThrow(() -> new PersonNotFoundException(id));

        // 1) the client edited stale data -> reject instead of overwriting someone else's change
        if (!Objects.equals(person.getVersion(), command.getVersion())) {
            throw new VersionConflictException(id, command.getVersion(), person.getVersion());
        }
        if (!person.getPesel().equals(command.getPesel())
                && personRepository.existsByPeselAndIdNot(command.getPesel(), id)) {
            throw new DuplicatePeselException(command.getPesel());
        }

        typeRegistry.update(person, command);

        // 2) someone committed between our read and our write -> @Version makes the UPDATE affect 0 rows
        //    and Hibernate throws ObjectOptimisticLockingFailureException (mapped to 409)
        personRepository.flush();
        return typeRegistry.toDto(person);
    }
}
