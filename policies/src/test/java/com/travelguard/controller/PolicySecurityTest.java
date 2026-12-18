package com.travelguard.controller;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.travelguard.config.SecurityConfig;
import com.travelguard.dto.PolicyDto;
import com.travelguard.mappers.PolicyMapper;
import com.travelguard.model.Policy;
import com.travelguard.service.policy.PolicyService;
import com.travelguard.support.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testeaza regulile de acces cu SecurityConfig-ul real (nu cel implicit din @WebMvcTest).
 * Doua nivele:
 *  1. jwt() din spring-security-test -> sare peste semnatura, testeaza doar @PreAuthorize.
 *  2. token semnat real cu secretul de test -> testeaza JwtDecoder + maparea claim-ului "roles".
 */
@WebMvcTest(PolicyController.class)
@Import(SecurityConfig.class)
class PolicySecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PolicyService policyService;

    @MockBean
    private PolicyMapper policyMapper;

    @Value("${app.jwt.secret}")
    private String secret;

    // ---------- nivelul 1: reguli de autorizare ----------

    @Test
    void anonymous_getPolicies_returns401() throws Exception {
        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customer_getPolicies_returns403_andNothingIsRead() throws Exception {
        // USER = client (signup public): lista tuturor polițelor e doar pentru personal
        mockMvc.perform(get("/api/policies").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());

        verify(policyService, never()).findAll();
    }

    @Test
    void moderator_getPolicies_returns200() throws Exception {
        given(policyMapper.toDtoList(any())).willReturn(List.of(new PolicyDto()));

        mockMvc.perform(get("/api/policies").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MODERATOR"))))
                .andExpect(status().isOk());
    }

    @Test
    void user_deletePolicy_returns403_andNothingIsDeleted() throws Exception {
        mockMvc.perform(delete("/api/policy/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());

        // 403 trebuie sa vina INAINTE de logica: serviciul nu e atins deloc
        verify(policyService, never()).deleteById(anyInt());
    }

    @Test
    void admin_deletePolicy_returns200() throws Exception {
        stubDeletablePolicy();

        mockMvc.perform(delete("/api/policy/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        verify(policyService).deleteById(1);
    }

    // ---------- nivelul 2: token real, semnat HS256 ----------

    @Test
    void realToken_withAdminRole_canDelete() throws Exception {
        stubDeletablePolicy();
        String token = signedToken(secret, List.of("ROLE_ADMIN"), Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(delete("/api/policy/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void realToken_withUserRole_cannotDelete() throws Exception {
        String token = signedToken(secret, List.of("ROLE_USER"), Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(delete("/api/policy/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenSignedWithOtherSecret_returns401() throws Exception {
        String forged = signedToken("another-secret-of-at-least-32-bytes-xxxxxx", List.of("ROLE_ADMIN"),
                Instant.now().plus(5, ChronoUnit.MINUTES));

        mockMvc.perform(get("/api/policies").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredToken_returns401() throws Exception {
        // expirat de 1h, mult peste clock skew-ul implicit de 60s
        String expired = signedToken(secret, List.of("ROLE_ADMIN"), Instant.now().minus(1, ChronoUnit.HOURS));

        mockMvc.perform(get("/api/policies").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    // ---------- nivelul 3: ierarhia de roluri (ADMIN > MODERATOR > USER) ----------

    /**
     * Pozitiv: ierarhia e legata de @PreAuthorize. Adminul are in token DOAR ROLE_ADMIN,
     * deci trece de hasRole('MODERATOR') numai daca ierarhia ii adauga ROLE_MODERATOR.
     * Fara ierarhie: 403.
     */
    @Test
    void admin_inheritsModeratorRole_onModeratorEndpoint() throws Exception {
        mockMvc.perform(get("/api/type").header("Authorization", TestTokens.bearer(secret, "ROLE_ADMIN")))
                .andExpect(status().isOk());
    }

    /**
     * Negativ: ierarhia merge doar in jos si @PreAuthorize inca restrictioneaza.
     * Testul pozitiv de mai sus ar fi verde si daca method security ar fi oprita
     * (adminul e autentificat); acesta ar pica.
     */
    @Test
    void user_doesNotInheritModeratorRole_onModeratorEndpoint() throws Exception {
        mockMvc.perform(get("/api/exportToExcel").header("Authorization", TestTokens.bearer(secret, "ROLE_USER")))
                .andExpect(status().isForbidden());

        // 403 vine inainte de logica: exportul nu ruleaza deloc
        verify(policyService, never()).exportExcel();
    }

    // ---------- helpers ----------

    private void stubDeletablePolicy() {
        PolicyDto dto = new PolicyDto();
        dto.setPolicyId(1);
        given(policyService.findById(1)).willReturn(new Policy());
        given(policyMapper.toDto(any(Policy.class))).willReturn(dto);
        given(policyService.deleteById(1)).willReturn(true);
    }

    /** Emite un token la fel ca auth: HS256, subject, claim "roles". */
    private static String signedToken(String secret, List<String> roles, Instant expiresAt) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("test-user")
                .issuedAt(expiresAt.minus(30, ChronoUnit.MINUTES))
                .expiresAt(expiresAt)
                .claim("roles", roles)
                .build();

        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
