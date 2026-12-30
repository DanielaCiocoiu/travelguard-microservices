package com.travelguard.controller;

import com.travelguard.support.PostgresIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import static com.travelguard.support.TestTokens.bearer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;

/**
 * Listele paginate de persoane, pe un server real, cu numărarea query-urilor.
 *
 * Mapper-ul citește colecția LAZY policyList ca să scoată policyIds. Testul dovedește două lucruri:
 * maparea rulează în tranzacție (altfel 500 din LazyInitializationException) și polițele întregii
 * pagini vin dintr-un singur query (@BatchSize), nu câte unul pe persoană (N+1).
 *
 * Date: seed-ul Flyway real (PostgreSQL), 21 de persoane.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false",
                "spring.jpa.properties.hibernate.generate_statistics=true"})
class PersonPageIntegrationTest extends PostgresIntegrationTest {

    @Autowired
    private WebTestClient client;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Value("${app.jwt.secret}")
    private String secret;

    private Statistics statistics;

    @BeforeEach
    void resetStatistics() {
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void page_returnsDtosWithPolicyIds_inThreeQueries() {
        client.get().uri("/api/persons/page?page=0&size=5&sort=id")
                .header("Authorization", bearer(secret, "ROLE_MODERATOR"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(21)
                .jsonPath("$.content.length()").isEqualTo(5)
                .jsonPath("$.content[*].id").value(contains(1, 2, 3, 4, 5))
                .jsonPath("$.content[3].policyIds").value(containsInAnyOrder(9, 10, 11))
                .jsonPath("$.content[4].policyIds").value(empty());

        // 1 = persoanele din pagină, 2 = count pentru totalElements, 3 = polițele celor 5 persoane (IN).
        // Fără @BatchSize ar fi 2 + 5 = 7, adică N+1.
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(3);
    }

    @Test
    void nationality_isPagedAndSortedByNameByDefault() {
        // 6 persoane romanian în seed; implicit sort=name
        client.get().uri("/api/nationality/romanian?size=2")
                .header("Authorization", bearer(secret, "ROLE_MODERATOR"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(6)
                .jsonPath("$.content[*].name").value(contains("Ana Ion", "Ioana Garan"))
                .jsonPath("$.content[0].policyIds").value(containsInAnyOrder(1, 3, 6));
    }

    @Test
    void customer_cannotReadAnotherCustomer_byChangingTheId() {
        // BOLA: signup e public și dă ROLE_USER, deci USER = client. Un client nu are voie să citească
        // datele altui client schimbând id-ul din URL. Clienții își vor vedea doar datele lor prin /api/me/**.
        client.get().uri("/api/person/7")
                .header("Authorization", bearer(secret, "ROLE_USER"))
                .exchange()
                .expectStatus().isForbidden();
    }
}
