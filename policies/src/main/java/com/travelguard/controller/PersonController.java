package com.travelguard.controller;
import com.travelguard.dto.LinkAccountRequest;
import com.travelguard.dto.PersonDto;
import com.travelguard.mappers.PersonMapper;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import com.travelguard.service.person.PersonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PersonController {
    private static final Logger logger = LoggerFactory.getLogger(PersonController.class);

    private final PersonService personService;
    private final PersonMapper personMapper;

    public PersonController(PersonService personService, PersonMapper personMapper) {
        this.personService = personService;
        this.personMapper = personMapper;
    }

    @Operation(summary = "Get all persons")
    @PreAuthorize("hasRole('MODERATOR')")
    @GetMapping("/persons")
    public ResponseEntity<List<PersonDto>> findAll() {
        List<Person> personList = personService.findAll();
        List<PersonDto> personDtoList = personMapper.toDtoList(personList);
        if (personDtoList.isEmpty()) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(personDtoList, HttpStatus.OK);
    }


    @Operation(summary = "Get a persons by its id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Found the person",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = Policy.class))}),
            @ApiResponse(responseCode = "400", description = "Invalid id supplied",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "Person not found",
                    content = @Content)})
    @GetMapping("/person/{id}")
    @PreAuthorize("hasRole('MODERATOR')")
    public ResponseEntity<PersonDto> getPersonId(@PathVariable int id) {
        Person person = personService.findById(id);
        PersonDto personDto = personMapper.toDto(person);
        return new ResponseEntity<>(personDto, HttpStatus.OK);
    }


    @Operation(summary = "Create a person")
    @PostMapping("/person")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MODERATOR')")
    public PersonDto addNewPerson(@Valid @RequestBody PersonDto personDto) {
        // null = entitate noua -> persist. Cu 0, Spring Data face merge, iar Hibernate 6.6 arunca
        // OptimisticLockException (id generat, dar fara rand in DB); inainte facea INSERT.
        personDto.setId(null);
        Person personToBeSaved = personMapper.toEntity(personDto);
        Person personSaved = personService.save(personToBeSaved);
        logger.info("Created new person {}", personSaved);
        return personMapper.toDto(personSaved);
    }

    @Operation(summary = "Update a person")
    @PutMapping("/person/{id}")
    @PreAuthorize("hasRole('MODERATOR')")
    public PersonDto updatePerson(@PathVariable int id, @Valid @RequestBody PersonDto request) {
        Person updated = personService.update(id, request);
        logger.info("Updated person with ID: {}", id);
        // Tranzacția s-a închis: policyList e citibilă doar pentru că findById are @EntityGraph.
        // Răspunsul expune doar id-urile polițelor, nu entități (vezi PersonUpdateIntegrationTest).
        return personMapper.toDto(updated);
    }

    // Sub-resursă separată de PUT /person/{id}: dreptul de a edita numele nu include
    // dreptul de a muta dosarul pe alt cont. Moderatorul vine din JWT (validat deja de
    // resource server), nu din body.
    @Operation(summary = "Link a person to a customer account")
    @PutMapping("/person/{id}/account")
    @PreAuthorize("hasRole('MODERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkAccount(@PathVariable int id,
                            @Valid @RequestBody LinkAccountRequest request,
                            @AuthenticationPrincipal Jwt jwt) {
        personService.linkAccount(id, request.username(), jwt.getSubject());
        logger.info("Person {} linked to account {} by {}", id, request.username(), jwt.getSubject());
    }


    @Operation(summary = "Delete a person")
    @DeleteMapping("/person/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('MODERATOR')")
    public ResponseEntity<String> deletePerson(@PathVariable(value = "id") int id) {
        PersonDto personDto = personMapper.toDto(personService.findById(id));
        personService.deleteById(personDto.getId());
        logger.info("Deleted person with id: + " + id);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    // GET /api/persons/page?page=0&size=20&sort=name,asc  (page, size, sort sunt opționale)
    @Operation(summary = "Get persons in pages")
    @PreAuthorize("hasRole('MODERATOR')")
    @GetMapping("/persons/page")
    public Page<PersonDto> getPersonsInPages(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return personService.findPage(pageable);
    }

    // GET /api/nationality/romanian?page=0&size=2
    @Operation(summary = "Get persons by nationality, in pages")
    @PreAuthorize("hasRole('MODERATOR')")
    @GetMapping("/nationality/{nationality}")
    public Page<PersonDto> findPersonsByNationality(@PathVariable String nationality,
                                                    @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return personService.findPersonsByNationality(nationality, pageable);
    }

}
