package com.example.people.person.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import com.example.people.common.api.PageResponse;
import com.example.people.person.command.CreatePersonCommand;
import com.example.people.person.command.UpdatePersonCommand;
import com.example.people.person.dto.PersonDto;
import com.example.people.person.service.PersonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Tag(name = "People", description = "Create, edit and search people of every type")
@RestController
@RequestMapping("/api/people")
@RequiredArgsConstructor
public class PersonController {

    private static final Set<String> PAGING_PARAMETERS = Set.of("page", "size", "sort");

    private final PersonService personService;

    /**
     * The single search endpoint. Every query parameter other than {@code page/size/sort} is a criterion,
     * e.g. {@code ?type=EMPLOYEE&lastName=kow&currentSalaryFrom=5000&ageTo=40&page=0&size=20&sort=lastName,asc}.
     */
    @Operation(summary = "Search people by any criteria, with pagination")
    @GetMapping
    public PageResponse<PersonDto> search(@Parameter(hidden = true) @RequestParam Map<String, String> parameters,
                                          @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Map<String, String> criteria = new LinkedHashMap<>(parameters);
        criteria.keySet().removeAll(PAGING_PARAMETERS);
        return personService.search(criteria, pageable);
    }

    /**
     * The single create endpoint for every person type; {@code "type"} in the body selects the type.
     */
    @Operation(summary = "Create a person of any type", description = "`type` selects the person type and its fields.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PersonDto create(@Valid @RequestBody CreatePersonCommand command) {
        return personService.create(command);
    }

    /**
     * The single edit endpoint for every person type; {@code "version"} in the body enables optimistic locking.
     */
    @Operation(summary = "Edit a person", description = "`version` must match the current version (optimistic locking), otherwise 409.")
    @PutMapping("/{id}")
    public PersonDto update(@PathVariable Long id, @Valid @RequestBody UpdatePersonCommand command) {
        return personService.update(id, command);
    }
}
