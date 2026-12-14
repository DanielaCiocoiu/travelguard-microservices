package com.travelguard.service.person;

import com.travelguard.dto.PersonDto;
import com.travelguard.model.Person;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

public interface PersonService {

    List<Person> findAll();

    Person findById(Integer theId);

    Person save(Person person);

    Person update(Integer id, PersonDto request);

    Boolean deleteById(Integer theId);

    Iterable<Person> getPersonsSortedAlphabetically(Sort sort);

    Iterable<Person> getPersonsInPages(Pageable pageable);

    List<Person> findPersonsByNationality(String nationality, Pageable pageable);

   }
