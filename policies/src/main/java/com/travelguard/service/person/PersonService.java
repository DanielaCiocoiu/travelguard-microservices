package com.travelguard.service.person;

import com.travelguard.dto.PersonDto;
import com.travelguard.model.Person;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PersonService {

    List<Person> findAll();

    Person findById(Integer theId);

    Person save(Person person);

    Person update(Integer id, PersonDto request);

    Boolean deleteById(Integer theId);

    void linkAccount(Integer id, String username, String linkedBy);

    Page<PersonDto> findPersonsByNationality(String nationality, Pageable pageable);

    Page<PersonDto> findPage(Pageable pageable);

}
