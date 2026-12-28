package com.travelguard.service.person;

import com.travelguard.dto.PersonDto;
import com.travelguard.error.person.AccountLinkConflictException;
import com.travelguard.error.person.PersonHasPoliciesException;
import com.travelguard.error.person.PersonNotFoundException;
import com.travelguard.mappers.PersonMapper;
import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PersonServiceIml implements PersonService {

    private final PersonRepository personRepository;
    private final PersonMapper personMapper;

    public PersonServiceIml(PersonRepository personRepository, PersonMapper personMapper) {
        this.personRepository = personRepository;
        this.personMapper = personMapper;
    }

    // Maparea rulează în tranzacție: mapper-ul citește policyList (LAZY), iar @BatchSize o încarcă
    // pentru toată pagina dintr-un query. În afara tranzacției ar fi LazyInitializationException.
    // readOnly: fără dirty checking la flush, iar intenția e explicită.
    @Transactional(readOnly = true)
    @Override
    public Page<PersonDto> findPage(Pageable pageable) {
        return personRepository.findAll(pageable).map(personMapper::toDto);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<PersonDto> findPersonsByNationality(String nationality, Pageable pageable) {
        return personRepository.findPersonsByNationality(nationality, pageable).map(personMapper::toDto);
    }

    @Override
    public List<Person> findAll() {
        return personRepository.findAll();
    }

    @Override
    public Person findById(Integer theId) {
        return personRepository.findById(theId)
                .orElseThrow(() -> new PersonNotFoundException("Person id not found - " + theId));
    }


    public Person findByUserName(String userName) {
        return personRepository.findByUserName(userName)
                .orElseThrow(() -> new PersonNotFoundException("This account is not linked to a customer record yet "));
    }

    @Override
    public Person save(Person person) {
        // Vârsta (18-60) se validează pe PersonDto (@Valid -> 400) și, ca plasă de siguranță,
        // pe entitate la persist (ConstraintViolationException -> 400 în ApiExceptionHandler).
        // Înainte: save() rula ÎNAINTE de verificarea vârstei, iar verificarea (< 0) era cod mort.
        return personRepository.save(person);
    }

    @Transactional
    @Override
    public Person update(Integer id, PersonDto request) {
        // Entitatea încărcată în tranzacție e managed: dirty checking scrie UPDATE-ul la commit, fără save().
        Person person = personRepository.findById(id)
                .orElseThrow(() -> new PersonNotFoundException("Person id not found - " + id));

        person.setName(request.getName());
        person.setAge(request.getAge());
        person.setNationality(request.getNationality());
        return person;
    }

    @Transactional
    @Override
    public void linkAccount(Integer id, String username, String linkedBy) {
        Person person = personRepository.findById(id)
                .orElseThrow(() -> new PersonNotFoundException("Person id not found - " + id));

        // Fără re-legare: o suprascriere ar pierde cine și când a legat prima dată (audit).
        // O corectură va fi o operație explicită de dezlegare, auditată separat.
        if (person.getUserName() != null) {
            throw new AccountLinkConflictException("Person " + id + " is already linked to an account");
        }
        // Verificarea dă un mesaj clar; UNIQUE din V4 rămâne plasa de siguranță pentru două cereri
        // simultane (DataIntegrityViolationException -> 409 în ApiExceptionHandler).
        if (personRepository.existsByUserName(username)) {
            throw new AccountLinkConflictException("Account " + username + " is already linked to another person");
        }

        // Entitate managed: dirty checking scrie UPDATE-ul la commit, fără save().
        person.linkAccount(username, linkedBy, LocalDateTime.now());
    }

    @Override
    public Boolean deleteById(Integer theId) {
        Person person = personRepository.findById(theId)
                .orElseThrow(() -> new PersonNotFoundException("Did not find person with Id: " + theId));
        // findById încarcă policyList prin @EntityGraph, deci verificarea nu adaugă o interogare.
        // Polițele sunt înregistrări reglementate: ștergerea e refuzată (409), nu propagată.
        // FK-ul din V3 rămâne plasa de siguranță pentru o poliță creată între verificare și delete.
        int policyCount = person.getPolicyList().size();
        if (policyCount > 0) {
            throw new PersonHasPoliciesException(theId, policyCount);
        }
        personRepository.delete(person);
        return true;
    }
}
