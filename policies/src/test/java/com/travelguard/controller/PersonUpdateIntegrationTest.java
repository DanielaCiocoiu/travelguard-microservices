package com.travelguard.controller;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.travelguard.model.Person;
import com.travelguard.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD;

/**
 * PUT /api/person/{id} pe un server real (RANDOM_PORT), cu verificare și în DB, nu doar în răspuns.
 *
 * Bug-ul acoperit apare între straturi: tranzacția se închide în service, apoi mapper-ul atinge
 * colecția LAZY policyList (open-in-view=false). Rezultatul era 500 pentru o modificare deja salvată.
 * Un test cu service mock-uit nu îl poate prinde.
 *
 * Fără @Transactional pe test: tranzacția testului ar ține sesiunea deschisă și colecția s-ar încărca
 * fără excepție, iar rollback-ul ar împiedica orice commit. Cu RANDOM_PORT cererea rulează pe thread-ul
 * serverului, cu tranzacția ei proprie; starea se resetează cu @DirtiesContext.
 *
 * Date: seed-ul Flyway real (H2). Persoana 4 are polițele 9, 10, 11; 999 nu există.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@DirtiesContext(classMode = AFTER_EACH_TEST_METHOD)
class PersonUpdateIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Value("${app.jwt.secret}")
    private String secret;

    @Autowired
    private PersonRepository personRepository;

    @Test
    void unknownPerson_returns404ProblemDetail() {
        client.put().uri("/api/person/999")
                .header("Authorization", bearer("ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Kevin", "age", 40, "nationality", "french"))
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Person id not found - 999")
                .jsonPath("$.trace").doesNotExist();
    }

    @Test
    void invalidAge_returns400_withFieldError() {
        Person before = personRepository.findById(4).orElseThrow();

        client.put().uri("/api/person/4")
                .header("Authorization", bearer("ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Kevin", "age", 70, "nationality", "french"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Validation failed")
                .jsonPath("$.errors.age").isEqualTo("Age must be less than or equal to 60")
                .jsonPath("$.trace").doesNotExist();

        // starea din DB, nu doar răspunsul
        Person after = personRepository.findById(4).orElseThrow();
        assertThat(after.getName()).isEqualTo(before.getName());
        assertThat(after.getAge()).isEqualTo(before.getAge());
    }

    @Test
    void update_changesScalarFields_andPersistsThem() {
        client.put().uri("/api/person/4")
                .header("Authorization", bearer("ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                // doar câmpurile editabile; id vine din URL, policyIds sunt read-only
                .bodyValue(Map.of("name", "Kevin", "age", 40, "nationality", "french"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(4)
                .jsonPath("$.name").isEqualTo("Kevin")
                .jsonPath("$.age").isEqualTo(40)
                .jsonPath("$.nationality").isEqualTo("french")
                // mapper-ul a citit colecția LAZY după commit fără excepție: regresia de azi
                .jsonPath("$.policyIds").value(containsInAnyOrder(9, 10, 11));

        // starea din DB, nu doar răspunsul
        Person saved = personRepository.findById(4).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Kevin");
        assertThat(saved.getAge()).isEqualTo(40);
    }

    @Test
    void update_ignoresPolicyIdsInRequest_andKeepsPolicies() {
        // 1. starea dinainte, din DB
        int before = personRepository.findById(4).orElseThrow().getPolicyList().size();
        assertThat(before).isPositive(); // altfel testul n-ar dovedi nimic: 0 == 0 trece oricum

        // 2. clientul „încearcă” să golească lista
        client.put().uri("/api/person/4")
                .header("Authorization", bearer("ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Kevin", "age", 40, "nationality", "french",
                        "policyIds", List.of()))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.policyIds.length()").isEqualTo(before); // răspunsul arată tot polițele

        // 3. starea de după, din DB
        int after = personRepository.findById(4).orElseThrow().getPolicyList().size();
        assertThat(after).isEqualTo(before);
    }

    /**
     * Token semnat real, la fel ca auth: HS256, claim "roles".
     */
    private String bearer(String role) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("test-" + role.toLowerCase())
                .issuedAt(now)
                .expiresAt(now.plus(5, ChronoUnit.MINUTES))
                .claim("roles", List.of(role))
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return "Bearer " + token;
    }
}
