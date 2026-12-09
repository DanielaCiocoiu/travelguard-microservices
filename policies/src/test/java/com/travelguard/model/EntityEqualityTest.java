package com.travelguard.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/** Unit test, fără Spring: contractul equals/hashCode/toString pe entități. */
class EntityEqualityTest {

    /** Persoană cu o poliță, legată în ambele sensuri (cum o încarcă Hibernate). */
    private static Person personWithOnePolicy() {
        Person person = Person.builder()
                .name("Ana")
                .age(30)
                .nationality("spanish")
                .policyList(new ArrayList<>())
                .build();
        person.addPolicy(Policy.builder().type(Type.VISITOR_INSURANCE).build()); // setează și policy.createdBy
        return person;
    }

    @Test
    void hashCodeAndToStringDoNotRecurseThroughTheBidirectionalRelation() {
        Person person = personWithOnePolicy();
        Policy policy = person.getPolicyList().get(0);

        assertThatCode(person::hashCode).doesNotThrowAnyException();
        assertThatCode(person::toString).doesNotThrowAnyException();
        assertThatCode(policy::hashCode).doesNotThrowAnyException();
        assertThatCode(policy::toString).doesNotThrowAnyException();
    }

    @Test
    void entityIsStillFoundInAHashSetAfterTheIdIsGenerated() {
        Person person = personWithOnePolicy();
        Set<Person> persons = new HashSet<>();
        persons.add(person);

        person.setId(42); // ce face persist() cu GenerationType.IDENTITY

        assertThat(persons).contains(person);
    }

    @Test
    void twoNewEntitiesWithTheSameDataAreNotEqual() {
        Person first = Person.builder().name("Ana").build();
        Person second = Person.builder().name("Ana").build();

        // fără id, nu știm dacă sunt același rând: două entități noi sunt distincte
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void entitiesWithTheSameIdAreEqualEvenIfOtherFieldsDiffer() {
        Person loaded = Person.builder().id(7).name("Ana").build();
        Person modified = Person.builder().id(7).name("Ana Maria").build();

        assertThat(loaded).isEqualTo(modified);
        assertThat(loaded.hashCode()).isEqualTo(modified.hashCode());
    }
}
