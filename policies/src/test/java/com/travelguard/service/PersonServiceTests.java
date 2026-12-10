package com.travelguard.service;

import com.travelguard.controller.Setup;
import com.travelguard.error.person.PersonHasPoliciesException;
import com.travelguard.model.BenefitAndLimit;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import com.travelguard.model.Type;
import com.travelguard.repository.PersonRepository;
import com.travelguard.service.person.PersonServiceIml;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PersonServiceTests {
    @InjectMocks
    private PersonServiceIml personServiceIml;
    @Mock
    private PersonRepository personRepository;

    private List<Person> personList;

    private static Person person, person1, person2;

    private static Policy policyOb;

    @BeforeAll
    static void initBeforeAll() {
        policyOb = Setup.policyBuilder(1, true, Type.MISSIONARY_INSURANCE, BenefitAndLimit.LAISURE_ACTIVITIES, 150.0,
                LocalDateTime.of(2022, 1, 1, 0, 0), LocalDateTime.of(2022, 12, 31, 0, 0));
        person = Setup.personBuilder("Maria", 22, "romanian", List.of(policyOb));
        person1 = Setup.personBuilder("Irina", 50, "american", List.of(policyOb));
        person2 = Setup.personBuilder("Iona", 22, "romanian", List.of(policyOb));
    }

    @BeforeEach
    public void beforeEachTestExecution() {
        personList = new ArrayList<>();
    }

    @Test
    public void shouldReturnAllPersons() {
        personList = List.of(person, person1, person2);
        given(personRepository.findAll()).willReturn(personList);
        List<Person> expected = personServiceIml.findAll();
        assertEquals(expected, personList);
        verify(personRepository, times(1)).findAll();
    }

    @Test
    void whenGetAllPersonsReturnEmptyList() {
        lenient().when(personRepository.findAll()).thenReturn(personList);
        assertThat(personServiceIml.findAll()).isEqualTo(personList);
        verify(personRepository, times(1)).findAll();
    }

    @Test
    public void whenSavePerson_shouldReturnPerson() {
        Person person = person1;
        when(personRepository.save(ArgumentMatchers.any(Person.class))).thenReturn(person);
        Person created = personServiceIml.save(person);
        assertThat(created.getId()).isSameAs(person.getId());
        verify(personRepository).save(person);
    }

    @Test
    public void whenGivenId_shouldDeletePerson_ifFoundWithoutPolicies() {
        var person = Setup.personBuilder("Iona", 22, "romanian", List.of());
        person.setId(2);
        when(personRepository.findById(2)).thenReturn(Optional.of(person));
        personServiceIml.deleteById(2);
        verify(personRepository).delete(person);
    }

    @Test
    public void whenPersonHasPolicies_deleteIsRejected_andNothingIsDeleted() {
        var person = Setup.personBuilder("Iona", 22, "romanian", List.of(policyOb));
        person.setId(3);
        when(personRepository.findById(3)).thenReturn(Optional.of(person));

        assertThatThrownBy(() -> personServiceIml.deleteById(3))
                .isInstanceOf(PersonHasPoliciesException.class)
                .hasMessageContaining("1 policies");
        verify(personRepository, never()).delete(any(Person.class));
    }

    @Test
    public void whenUpdatePerson_shouldUpdatePerson_ifFound() {
        var person = person1;
        person.setId(2);
        lenient().when(personRepository.findById(person.getId())).thenReturn(Optional.of(person));
        personServiceIml.save(person);
        verify(personRepository).save(person);
    }

    @Test
    public void testGetPersonsInPages() {
        Pageable pageable = PageRequest.of(0, 10);
        personList = List.of(person, person1, person2);
        Page<Person> page = new PageImpl<>(personList, pageable, personList.size());
        Mockito.when(personRepository.findAll(pageable)).thenReturn(page);
        Iterable<Person> result = personServiceIml.getPersonsInPages(pageable);
        assertNotNull(result);
    }
}
