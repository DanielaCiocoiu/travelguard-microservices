package com.travelguard.service.person;

import com.travelguard.dto.PersonDto;
import com.travelguard.error.person.PersonNotFoundException;
import com.travelguard.error.person.PersonHasPoliciesException;
import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PersonServiceIml implements PersonService {

    private final PersonRepository personRepository;

    public PersonServiceIml(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    @Override
    public Iterable<Person> getPersonsSortedAlphabetically(Sort sort) {
        return personRepository.findAll(sort);
    }

    @Override
    public Iterable<Person> getPersonsInPages(Pageable pageable) {
        return personRepository.findAll(pageable).getContent();
    }

    @Override
    public List<Person> findPersonsByNationality(String nationality, Pageable pageable) {
        return personRepository.findPersonsByNationality(nationality, pageable);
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
