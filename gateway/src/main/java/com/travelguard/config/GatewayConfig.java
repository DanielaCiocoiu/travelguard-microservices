package com.travelguard.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Doar routing. Autentificarea e facuta de Spring Security (SecurityConfig), inainte de orice ruta,
 * deci nu mai depinde de un filtru pus manual pe fiecare ruta.
 * Header-ul Authorization e trimis mai departe neschimbat: serviciile din aval valideaza si ele JWT-ul.
 */
@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth", r -> r.path("/auth/**").uri("lb://AUTH"))
                .route("policies", r -> r.path("/api/**").uri("lb://POLICIES"))
                .route("rest", r -> r.path("/restTemplate/**").uri("lb://REST"))
                .route("email", r -> r.path("/apiEmail/**").uri("lb://EMAIL"))
                .build();
    }
}
