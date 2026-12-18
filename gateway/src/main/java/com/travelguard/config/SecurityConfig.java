package com.travelguard.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * gateway = OAuth2 Resource Server pe WebFlux (acelasi mecanism ca in policies, varianta reactive).
 * Inlocuieste AuthenticationFilter + RouteValidator + JwtUtil:
 *  - se aplica tuturor cererilor, deci nu poate fi ocolit de o ruta noua sau de discovery locator;
 *  - token lipsa / semnatura gresita / expirat -> 401 (nu 500);
 *  - potrivire exacta de path (PathPattern), nu String.contains.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    static final String ROLES_CLAIM = "roles";

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                // API stateless cu Bearer token: fara cookie de sesiune, deci CSRF nu se aplica
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers("/auth/signin", "/auth/signup", "/auth/test/all").permitAll()
                        .pathMatchers("/actuator/health").permitAll()
                        // defense in depth: auth verifica si el @PreAuthorize pe AdminController
                        .pathMatchers("/auth/admin/**").hasRole("ADMIN")
                        .pathMatchers("/apiEmail/policy-report").hasRole("ADMIN")
                        // restul: doar autentificat; rolul exact il decide fiecare serviciu
                        .anyExchange().authenticated())
                .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    /** Aceiasi bytes ca auth: Keys.hmacShaKeyFor(secret.getBytes()). Verifica semnatura + exp (skew 60s). */
    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secret) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusReactiveJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    /** Claim-ul "roles" contine deja prefixul ROLE_, deci prefix gol (implicit ar fi SCOPE_). */
    private ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(ROLES_CLAIM);
        authorities.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}
