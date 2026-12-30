package com.travelguard.controller;

import com.travelguard.support.PostgresIntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.travelguard.support.TestTokens.bearer;

/**
 * Datele se citesc doar prin controllere, unde sta @PreAuthorize. Cu spring-boot-starter-data-rest pe classpath,
 * fiecare repository devenea endpoint REST (citire si scriere) pentru orice utilizator autentificat.
 *
 * /profile exista doar daca Spring Data REST e activ, deci prinde revenirea lui indiferent de numele rutelor
 * (pluralul lui Person poate fi "persons" sau "people").
 * Token de ADMIN, ca 404 sa insemne "ruta nu exista", nu "rol insuficient".
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class NoRepositoryEndpointsTest extends PostgresIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Value("${app.jwt.secret}")
    private String secret;

    @ParameterizedTest
    @ValueSource(strings = {"/persons", "/people", "/policies", "/profile"})
    void repositories_areNotExposedAsEndpoints(String path) {
        client.get().uri(path)
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
                .exchange()
                .expectStatus().isNotFound();
    }
}
