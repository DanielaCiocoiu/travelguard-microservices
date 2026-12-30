package com.travelguard.repository;

import com.travelguard.support.PostgresIntegrationTest;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Fără tranzacție, ca în controller (open-in-view=false): ce nu s-a încărcat în repository
 * nu mai poate fi încărcat după. Seed V2: persoana 4 are polițele 9, 10 și 11.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED) // anulează tranzacția implicită din @DataJpaTest
class PersonLazyLoadingTest extends PostgresIntegrationTest {

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private PolicyRepository policyRepository;

    @Test
    void personFoundByIdComesWithItsPolicies() {
        Person person = personRepository.findById(4).orElseThrow();

        // @EntityGraph le-a adus în același SELECT; altfel aici ar fi LazyInitializationException
        assertThat(person.getPolicyList()).hasSize(3);
    }

    @Test
    void policyOwnerIdIsAvailableWithoutLoadingTheOwner() {
        Policy policy = policyRepository.findById(9).orElseThrow();

        // proxy-ul LAZY știe id-ul (e chiar valoarea din person_id), fără query
        assertThat(policy.getCreatedBy().getId()).isEqualTo(4);
        // dar orice alt câmp al proprietarului cere sesiunea, care nu mai există
        assertThatThrownBy(() -> policy.getCreatedBy().getName())
                .isInstanceOf(LazyInitializationException.class);
    }

    @Test
    void personsFromFindAllComeWithTheirPolicies() {
        List<Person> persons = personRepository.findAll();

        assertThat(persons).hasSize(21);
        assertThat(persons.stream().mapToInt(p -> p.getPolicyList().size()).sum())
                .as("toate cele 21 de polițe, accesibile fără sesiune")
                .isEqualTo(21);
    }
}
