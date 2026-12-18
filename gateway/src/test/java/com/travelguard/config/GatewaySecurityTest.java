package com.travelguard.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Gateway-ul complet (rute + securitate), fara Eureka si fara servicii in spate.
 * Cererile care trec de securitate ajung la load balancer, care nu gaseste nicio instanta -> 503.
 * Deci: 401/403 = oprit de securitate, 503 = a trecut de securitate si a ajuns la routing.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false",
                "app.jwt.secret=" + GatewaySecurityTest.SECRET
        })
class GatewaySecurityTest {

    static final String SECRET = "test-secret-of-at-least-32-bytes-for-hs256!!";
    private static final int ROUTED_NO_INSTANCE = 503;

    @Autowired
    private WebTestClient client;

    @Test
    void anonymous_onProtectedRoute_returns401() {
        client.get().uri("/api/policies").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void anonymous_onSignin_isRouted() {
        client.post().uri("/auth/signin").exchange()
                .expectStatus().isEqualTo(ROUTED_NO_INSTANCE);
    }

    @Test
    void publicPathInsideAnotherPath_isNotPublic() {
        // vechiul RouteValidator folosea contains("/auth/signup") -> aceasta cerere trecea fara token
        client.get().uri("/api/policies/auth/signup").exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void discoveryLocatorRoute_doesNotExist() {
        // inainte: discovery locator crea /POLICIES/** fara AuthenticationFilter.
        // Acum, chiar si cu token valid, ruta nu exista -> 404 (nu 503 = rutat)
        client.get().uri("/POLICIES/api/policies")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_USER"), inMinutes(5)))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void validToken_isRouted() {
        client.get().uri("/api/policies")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_USER"), inMinutes(5)))
                .exchange()
                .expectStatus().isEqualTo(ROUTED_NO_INSTANCE);
    }

    @Test
    void tokenSignedWithOtherSecret_returns401() {
        client.get().uri("/api/policies")
                .header(HttpHeaders.AUTHORIZATION,
                        bearer("another-secret-of-at-least-32-bytes-xxxxxx", List.of("ROLE_ADMIN"), inMinutes(5)))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void expiredToken_returns401_not500() {
        // vechiul JwtUtil lasa ExpiredJwtException sa iasa din filtru -> 500
        client.get().uri("/api/policies")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_ADMIN"), inMinutes(-60)))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void headerWithoutBearerPrefix_returns401() {
        String rawToken = bearer(SECRET, List.of("ROLE_USER"), inMinutes(5)).substring("Bearer ".length());

        client.get().uri("/api/policies")
                .header(HttpHeaders.AUTHORIZATION, rawToken)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void user_onAdminEndpoint_returns403() {
        client.put().uri("/auth/admin/users/alice/roles")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_USER"), inMinutes(5)))
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void admin_onAdminEndpoint_isRouted() {
        client.put().uri("/auth/admin/users/alice/roles")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_ADMIN"), inMinutes(5)))
                .exchange()
                .expectStatus().isEqualTo(ROUTED_NO_INSTANCE);
    }

    @Test
    void email_onPolicyReportEndpoint_returns403() {
        client.post().uri("/apiEmail/policy-report")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_USER"), inMinutes(5)))
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void email_onPolicyReportEndpoint_isRouted() {
        client.post().uri("/apiEmail/policy-report")
                .header(HttpHeaders.AUTHORIZATION, bearer(SECRET, List.of("ROLE_ADMIN"), inMinutes(5)))
                .exchange()
                .expectStatus().isEqualTo(ROUTED_NO_INSTANCE);
    }

    // ---------- helpers ----------

    private static Instant inMinutes(long minutes) {
        return Instant.now().plus(minutes, ChronoUnit.MINUTES);
    }

    /**
     * Emite un token la fel ca auth: HS256, subject, claim "roles".
     */
    private static String bearer(String secret, List<String> roles, Instant expiresAt) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("test-user")
                .issuedAt(expiresAt.minus(30, ChronoUnit.MINUTES))
                .expiresAt(expiresAt)
                .claim("roles", roles)
                .build();

        return "Bearer " + encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
