package com.travelguard.service.jwt;

import com.travelguard.service.user.UserDetailsImpl;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Test unitar pur: constructor injection permite new JwtUtils(...) fara context Spring.
class JwtUtilsTest {

    static final String SECRET = "test-secret-of-at-least-32-bytes-for-hs256!!";

    private static Authentication auth(String... roles) {
        var authorities = java.util.Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList();
        var principal = new UserDetailsImpl("1", "daniela", "d@x.com", "pwd", authorities);
        return new UsernamePasswordAuthenticationToken(principal, null, authorities);
    }

    @Test
    void tokenContainsSubjectRolesAndConfiguredExpiration() {
        JwtUtils jwtUtils = new JwtUtils(SECRET, Duration.ofMinutes(10));

        String token = jwtUtils.generateJwtToken(auth("ROLE_USER", "ROLE_ADMIN"));

        // Verificam cu cheia construita ca in policies/gateway: bytes UTF-8 din acelasi string.
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build().parseClaimsJws(token).getBody();
        assertThat(claims.getSubject()).isEqualTo("daniela");
        assertThat(claims.get(JwtUtils.ROLES_CLAIM, List.class)).containsExactly("ROLE_USER", "ROLE_ADMIN");
        long ttl = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertThat(ttl).isEqualTo(Duration.ofMinutes(10).toMillis());
        assertThat(jwtUtils.validateJwtToken(token)).isTrue();
    }

    @Test
    void tokenSignedWithOtherSecretIsRejected() {
        String foreign = new JwtUtils("another-secret-of-at-least-32-bytes-long!!", Duration.ofMinutes(5))
                .generateJwtToken(auth("ROLE_ADMIN"));

        assertThat(new JwtUtils(SECRET, Duration.ofMinutes(5)).validateJwtToken(foreign)).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtUtils jwtUtils = new JwtUtils(SECRET, Duration.ofMinutes(-1));

        assertThat(jwtUtils.validateJwtToken(jwtUtils.generateJwtToken(auth("ROLE_USER")))).isFalse();
    }

    @Test
    void weakSecretFailsAtConstruction() {
        // 20 de caractere = 160 de biti < 256 -> fail fast la pornire, nu la primul login
        assertThatThrownBy(() -> new JwtUtils("only-twenty-chars!!!", Duration.ofMinutes(5)))
                .isInstanceOf(WeakKeyException.class);
    }
}
