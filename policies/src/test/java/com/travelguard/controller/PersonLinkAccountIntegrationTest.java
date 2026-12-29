package com.travelguard.controller;

import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.LocalDateTime;
import java.util.Map;

import static com.travelguard.support.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD;

/**
 * PUT /api/person/{id}/account pe server real (RANDOM_PORT): securitate, validare, reguli 409 și starea din DB.
 *
 * Date: seed-ul Flyway (H2); după V4 nicio persoană nu e legată de un cont. 999 nu există.
 * TestTokens pune subject = "test-" + rol în minuscule, deci MODERATOR-ul din teste e "test-role_moderator".
 * Fără @Transactional pe test (vezi PersonUpdateIntegrationTest); starea se resetează cu @DirtiesContext.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)
class PersonLinkAccountIntegrationTest {

    private static final String MODERATOR = "ROLE_MODERATOR";
    private static final String MODERATOR_SUBJECT = "test-role_moderator";

    @Autowired
    private WebTestClient client;

    @Value("${app.jwt.secret}")
    private String secret;

    @Autowired
    private PersonRepository personRepository;

    @Test
    void moderator_linksAccount_returns204_andStoresWhoAndWhen() {
        LocalDateTime start = LocalDateTime.now();

        link(4, MODERATOR, "ana.ion")
                .expectStatus().isNoContent();

        Person after = personRepository.findById(4).orElseThrow();
        assertThat(after.getUserName()).isEqualTo("ana.ion");
        assertThat(after.getLinkedBy()).isEqualTo(MODERATOR_SUBJECT);   // din JWT, nu din body
        assertThat(after.getLinkedAt()).isAfterOrEqualTo(start);
    }

    @Test
    void customer_cannotLinkAccount_returns403_andNothingIsStored() {
        link(4, "ROLE_USER", "ana.ion")
                .expectStatus().isForbidden();

        assertThat(personRepository.findById(4).orElseThrow().getUserName()).isNull();
    }

    @Test
    void accountAlreadyLinkedToAnotherPerson_returns409_andTargetStaysUnlinked() {
        linkInDb(1, "ana.ion");

        link(4, MODERATOR, "ana.ion")
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.detail").isEqualTo("Account ana.ion is already linked to another person");

        assertThat(personRepository.findById(4).orElseThrow().getUserName()).isNull();
    }

    @Test
    void personAlreadyLinked_returns409_andOriginalLinkIsKept() {
        linkInDb(4, "ana.ion");

        link(4, MODERATOR, "someone.else")
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.detail").isEqualTo("Person 4 is already linked to an account");

        Person after = personRepository.findById(4).orElseThrow();
        assertThat(after.getUserName()).isEqualTo("ana.ion");
        assertThat(after.getLinkedBy()).isEqualTo("agent.seed");          // auditul inițial, nesuprascris
    }

    @Test
    void unknownPerson_returns404() {
        link(999, MODERATOR, "ana.ion")
                .expectStatus().isNotFound();
    }

    @Test
    void missingUsername_returns400_withFieldError_andNothingIsStored() {
        client.put().uri("/api/person/4/account")
                .header("Authorization", bearer(secret, MODERATOR))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.username").isEqualTo("Username is required");

        assertThat(personRepository.findById(4).orElseThrow().getUserName()).isNull();
    }

    @Test
    void moderator_linksCustomerOver60_returns204_andAgeIsUnchanged() {
        link(2, MODERATOR, "vasile.milea")
                .expectStatus().isNoContent();

        Person after = personRepository.findById(2).orElseThrow();
        assertThat(after.getAge()).isEqualTo(85);
        assertThat(after.getUserName()).isEqualTo("vasile.milea");
        assertThat(after.getLinkedBy()).isEqualTo(MODERATOR_SUBJECT);
    }

    private WebTestClient.ResponseSpec link(int personId, String role, String username) {
        return client.put().uri("/api/person/{id}/account", personId)
                .header("Authorization", bearer(secret, role))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("username", username))
                .exchange();
    }

    // Starea inițială pusă direct în DB, nu prin endpoint: testul verifică regula, nu și calea de a ajunge la ea.
    private void linkInDb(int personId, String username) {
        Person person = personRepository.findById(personId).orElseThrow();
        person.linkAccount(username, "agent.seed", LocalDateTime.now());
        personRepository.save(person);   // entitate detașată (în afara unei tranzacții): aici save() e necesar
    }
}
