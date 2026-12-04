package com.travelguard.service.jwt;

import com.travelguard.service.user.UserDetailsImpl;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Emite si valideaza JWT-uri HS256.
 * Secretul vine din JWT_SECRET (acelasi string in auth, gateway si policies),
 * interpretat peste tot ca bytes UTF-8 -> aceeasi cheie HMAC in toate serviciile.
 */
@Component
public class JwtUtils {
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    public static final String ROLES_CLAIM = "roles";

    private final Key key;
    private final Duration expiration;

    // Constructor injection: campuri final, dependente explicite, testabil fara Spring.
    // Keys.hmacShaKeyFor arunca WeakKeyException sub 256 de biti -> aplicatia nu porneste (fail fast).
    public JwtUtils(@Value("${app.jwt.secret}") String secret,
                    @Value("${app.jwt.expiration:30m}") Duration expiration) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    public String generateJwtToken(Authentication authentication) {

        UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();

        // claim "roles" = complete list of authorities  (ex: ["ROLE_USER", "ROLE_MODERATOR"]).
        // Serviciile din aval (policies) construiesc GrantedAuthority direct din acest claim.
        List<String> roles = userPrincipal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        Map<String, Object> claims = new HashMap<>();
        claims.put(ROLES_CLAIM, roles);
        return doGenerateToken(claims, userPrincipal.getUsername());
    }

    private String doGenerateToken(Map<String, Object> claims, String subject) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + expiration.toMillis()))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }


/*    public Claims getAllClaimsFromToken(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }*/

    public String getUserNameFromJwtToken(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build()
                .parseClaimsJws(token).getBody().getSubject();
    }

    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(authToken).getBody();
            return true;
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        } catch(Exception e){
            logger.error("Some other exception in validate Jwt Token: {}", e.getMessage());
        }
        return false;
    }

}
