package com.travelguard.controller;

import com.travelguard.dto.PolicyDto;
import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.LocalDateTime;
import java.util.List;

import static com.travelguard.support.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD;

/**
 * GET /api/me/policies: clientul vede doar polițele dosarului legat de contul din token.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)
class MyPoliciesIntegrationTest {

    private static final String CUSTOMER = "test-role_user";   // subject-ul din TestTokens

    @Autowired
    private WebTestClient client;

    @Autowired
    private PersonRepository personRepository;

    @Value("${app.jwt.secret}")
    private String secret;

       @Test
    void linkedCustomer_getMyPolicies_returnsOnlyOwnPolicies() {
        linkInDb(4, CUSTOMER);

        List<PolicyDto> policies = getMyPolicies()
                .expectStatus().isOk()
                .expectBodyList(PolicyDto.class)
                .returnResult().getResponseBody();

        // id-urile exacte: pică și la findAll() (21), și la 3 polițe ale altcuiva
        assertThat(policies)
                .extracting(PolicyDto::getPolicyId)
                .containsExactlyInAnyOrder(9, 10, 11);
    }

    @Test
    void unlinkedCustomer_getMyPolicies_returns404() {
        linkInDb(4, "Miriam");
        getMyPolicies()
                .expectStatus().isNotFound();
    }

    @Test
    void linkedCustomerWithoutPolicies_getMyPolicies_returns200_andEmptyList() {
        linkInDb(16, CUSTOMER);

        List<PolicyDto> policies = getMyPolicies()
                .expectStatus().isOk()
                .expectBodyList(PolicyDto.class)
                .returnResult().getResponseBody();

        assertThat(policies).isEmpty();
    }

    @Test
    void invalidToken_getMyPolicies_returns401() {
        client.get().uri("/api/me/policies")
                .header("Authorization", bearer(secret, "Bearer invalid.jwt.token"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void anonymous_getMyPolicies_returns401() {
        client.get().uri("/api/me/policies")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    private WebTestClient.ResponseSpec getMyPolicies() {
        return client.get().uri("/api/me/policies")
                .header("Authorization", bearer(secret, "ROLE_USER"))
                .exchange();
    }

    private void linkInDb(int personId, String username) {
        Person person = personRepository.findById(personId).orElseThrow();
        person.linkAccount(username, "agent.seed", LocalDateTime.now());
        personRepository.save(person);
    }
}