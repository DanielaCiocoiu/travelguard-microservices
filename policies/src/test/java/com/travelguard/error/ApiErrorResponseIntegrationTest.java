package com.travelguard.error;

import com.travelguard.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Map;

import static com.travelguard.support.TestTokens.bearer;

/**
 * Contractul de erori al API-ului, verificat pe un server real (RANDOM_PORT), nu cu MockMvc:
 * MockMvc nu face dispatch-ul de eroare către /error, deci nu ar fi reprodus bug-urile de dinainte
 * (500 + stack trace la 404, body ignorat la @ResponseStatus(reason)).
 *
 * Date: seed-ul Flyway real (PostgreSQL). Persoana 4 are polițe; 999 nu există.
 *
 * Înainte de ApiExceptionHandler:  GET 999 -> 500 (+ trace),  POST age 70 -> 500,  DELETE 4 -> 400 (SQL în body)
 * După:                            404,                       400 (errors.age),   409
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
class ApiErrorResponseIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Value("${app.jwt.secret}")
    private String secret;

    @Test
    void unknownPerson_returns404ProblemDetail() {
        client.get().uri("/api/person/999")
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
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
        client.post().uri("/api/person")
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Test", "age", 130, "nationality", "romanian"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Validation failed")
                .jsonPath("$.errors.age").isEqualTo("Age must be less than or equal to 120")
                .jsonPath("$.trace").doesNotExist();
    }

    @Test
    void deletingPersonWithPolicies_returns409_withoutSqlDetails() {
        client.delete().uri("/api/person/4")
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Person has policies")
                .jsonPath("$.policyCount").isNumber()
                .jsonPath("$.detail").value(detail ->
                        org.assertj.core.api.Assertions.assertThat((String) detail)
                                .doesNotContain("FK_").doesNotContain("SQL"));

        // persoana există în continuare
        client.get().uri("/api/person/4")
                .header("Authorization", bearer(secret, "ROLE_ADMIN"))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void userRole_onAdminEndpoint_staysForbidden_notSwallowedAs500() {
        // handler-ul general (Exception -> 500) nu are voie să înghită AccessDeniedException de la @PreAuthorize
        client.delete().uri("/api/person/4")
                .header("Authorization", bearer(secret, "ROLE_USER"))
                .exchange()
                .expectStatus().isForbidden();
    }

}
