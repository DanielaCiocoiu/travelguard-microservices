package com.travelguard.repository;

import com.travelguard.support.PostgresIntegrationTest;
import com.travelguard.model.Person;
import com.travelguard.model.Policy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Câte instrucțiuni SQL trimite Hibernate pentru citirile de bază (N+1).
 * Seed V2: 21 de polițe, 21 de persoane.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.session_factory.statement_inspector="
        + "com.travelguard.repository.SqlStatementCounter")
class PolicyQueryCountTest extends PostgresIntegrationTest {

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private TestEntityManager em;

    @BeforeEach
    void resetCounter() {
        em.clear();                    // nimic din persistence context: fiecare citire merge în DB
        SqlStatementCounter.reset();   // numărăm doar ce face testul
    }

    @Test
    void loadingAllPoliciesIsASingleQuery() {
        List<Policy> policies = policyRepository.findAll();

        assertThat(policies).hasSize(21);
        assertThat(SqlStatementCounter.count())
                .as("instrucțiuni SQL pentru policyRepository.findAll()")
                .isEqualTo(1);
    }

    @Test
    void loadingAllPersonsIsASingleQuery() {
        List<Person> persons = personRepository.findAll();

        assertThat(persons).hasSize(21);
        assertThat(SqlStatementCounter.count())
                .as("instrucțiuni SQL pentru personRepository.findAll()")
                .isEqualTo(1);
    }
}
