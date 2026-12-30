package com.travelguard.controller;

import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import com.travelguard.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Map;

import static com.travelguard.support.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * POST /api/person ajunge pana la INSERT. Testele cu service mock-uit nu pot vedea diferenta
 * dintre persist si merge, adica exact ce s-a schimbat in Hibernate 6.6.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class PersonCreateIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Autowired
    private PersonRepository personRepository;

    @Value("${app.jwt.secret}")
    private String secret;

    @Test
    void moderator_createsPerson_returns201_withGeneratedId_andPersonIsStored() {
        client.post().uri("/api/person")
                .header("Authorization", bearer(secret, "ROLE_MODERATOR"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Elena Pop", "age", 30, "nationality", "romanian"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(22);   // seed-ul are 21

        Person saved = personRepository.findById(22).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Elena Pop");
    }
}
