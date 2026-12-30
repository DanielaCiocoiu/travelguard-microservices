package com.travelguard.repository;

import com.travelguard.support.PostgresIntegrationTest;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Rulează pe schema și seed-ul reale (Flyway), pe PostgreSQL.
 * În seed, persoana 4 deține polițele 9, 10 și 11.
 */
// TEMPORAR, pentru debug: valorile parametrilor din SQL (Hibernate 6). Se scoate după fix.
@DataJpaTest
class PolicyDeleteCascadeTest extends PostgresIntegrationTest {

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private TestEntityManager em;

    @Test
    void deletingAPolicyKeepsItsOwnerAndTheOwnersOtherPolicies() {
        long policiesBefore = policyRepository.count();
        long personsBefore = personRepository.count();

        policyRepository.deleteById(9);
        em.flush(); // DELETE-urile ajung în DB aici, deci o eventuală excepție apare pe linia asta, nu ascunsă în count()
        em.clear(); // citirile de mai jos merg în DB, nu în cache-ul de first level

        // SoftAssertions: vedem toate diferențele dintr-o rulare, nu doar prima
        SoftAssertions.assertSoftly(softly -> {
            softly.assertThat(policyRepository.count())
                    .as("polite ramase (trebuia ștearsa doar polița 9)")
                    .isEqualTo(policiesBefore - 1);
            softly.assertThat(personRepository.count())
                    .as("persoane ramase (nu trebuia ștearsa niciuna)")
                    .isEqualTo(personsBefore);
            softly.assertThat(personRepository.findById(4))
                    .as("proprietarul poliței 9")
                    .isPresent();
            softly.assertThat(policyRepository.findById(10))
                    .as("altă polița a aceluiași proprietar")
                    .isPresent();
        });
    }

    @Test
    void deletingAPersonWhoStillHasPoliciesIsRejectedByTheForeignKey() {
        personRepository.deleteById(4);

        // flush prin repository: Spring traduce excepția Hibernate în DataIntegrityViolationException
        assertThatThrownBy(() -> personRepository.flush())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
