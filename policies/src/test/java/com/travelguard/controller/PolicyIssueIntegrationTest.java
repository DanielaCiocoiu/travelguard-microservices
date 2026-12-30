package com.travelguard.controller;

import com.travelguard.support.PostgresIntegrationTest;
import com.travelguard.model.Policy;
import com.travelguard.repository.PolicyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Map;

import static com.travelguard.support.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regula de vârstă 18-60 se aplică la emiterea poliței, nu la modificarea ei.
 *
 * Seed: persoana 2 are 85 de ani și deține polița 2; persoana 19 are exact 60; polița 9 e a persoanei 4.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class PolicyIssueIntegrationTest extends PostgresIntegrationTest {

    private static final int AGED_85 = 2;
    private static final int AGED_60 = 19;

    @Autowired
    private WebTestClient client;

    @Autowired
    private PolicyRepository policyRepository;

    @Value("${app.jwt.secret}")
    private String secret;

    @Test
    void admin_issuesPolicyToCustomerOver60_returns422_andNothingIsStored() {
        long before = policyRepository.count();

        send(HttpMethod.POST, policy(0, AGED_85, 150))
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY)
                .expectBody()
                .jsonPath("$.detail").isEqualTo("A policy can only be issued to a person aged 18 to 60");

        assertThat(policyRepository.count()).isEqualTo(before);
    }

    @Test
    void admin_issuesPolicyToCustomerAgedExactly60_returns201_andPolicyIsStored() {
        long before = policyRepository.count();

        send(HttpMethod.POST, policy(0, AGED_60, 150))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.policyId").isEqualTo(22);   // id-ul generat (seed-ul are 21), nu cel din cerere

        assertThat(policyRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void admin_correctsPriceForCustomerOver60_returns200_andPriceIsStored() {
        send(HttpMethod.PUT, policy(2, AGED_85, 275))
                .expectStatus().isOk();

        assertThat(policyRepository.findById(2).orElseThrow().getPrice()).isEqualTo(275);
    }

    @Test
    void admin_updatesUnknownPolicy_returns404_andNothingIsCreated() {
        long before = policyRepository.count();

        send(HttpMethod.PUT, policy(999, 4, 150))
                .expectStatus().isNotFound();

        assertThat(policyRepository.count()).isEqualTo(before);
    }

    @Test
    void admin_movesPolicyToCustomerOver60_returns422_andOwnerIsUnchanged() {
        send(HttpMethod.PUT, policy(9, AGED_85, 150))
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        Policy after = policyRepository.findById(9).orElseThrow();
        assertThat(after.getCreatedBy().getId()).isEqualTo(4);
    }

    private WebTestClient.ResponseSpec send(HttpMethod method, Map<String, Object> body) {
        return client.method(method).uri("/api/policy")
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }

    private static Map<String, Object> policy(int policyId, int personId, double price) {
        return Map.of(
                "policyId", policyId,
                "personId", personId,
                "eligibility", 1,
                "validity", true,
                "type", "VISITOR_INSURANCE",
                "benefitAndLimit", "ACCIDENT_RISK",
                "price", price,
                "issueDate", "2026-01-01T00:00:00",
                "lastDayCoveragePeriod", "2026-12-31T00:00:00");
    }
}
