package com.mediconnect.medicaments.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Securite de MS1 (resource server OAuth2 / Keycloak).
 * Le token JWT est verifie ici aussi ; les roles sont controles methode par methode
 * dans les controllers avec @PreAuthorize (d'ou @EnableMethodSecurity).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** Nom du client Keycloak dont on lit les roles */
    private static final String CLIENT_ID = "mediconnect-gateway";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Acces libre : Swagger et Actuator
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/actuator/**").permitAll()
                        // Fiches lues par MS4 et MS5 via OpenFeign (MS4 appelle sans token, y compris
                        // depuis sa tache planifiee). De l'exterieur, la Gateway exige toujours un token.
                        .requestMatchers(HttpMethod.GET, "/api/medications/get/*", "/api/pharmacies/get/*").permitAll()
                        // Tout le reste : token obligatoire (roles verifies par @PreAuthorize)
                        .anyRequest().authenticated()
                )
                // Token absent ou invalide : meme format Problem Details que le reste de l'API
                .exceptionHandling(e -> e.authenticationEntryPoint(nonAuthentifie()))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(nonAuthentifie())
                );
        return http.build();
    }

    /** 401 : token absent, expire ou invalide (les 403 sont traites par GlobalExceptionHandler) */
    private AuthenticationEntryPoint nonAuthentifie() {
        return (request, response, ex) -> {
            String detail = "Token absent ou invalide : connectez-vous avec Keycloak";
            response.setStatus(401);
            response.setHeader("WWW-Authenticate", "Bearer");
            response.setContentType("application/problem+json;charset=UTF-8");
            response.getWriter().write(String.format(
                    "{\"type\":\"about:blank\",\"title\":\"Non authentifié\",\"status\":401,\"detail\":\"%s\",\"instance\":\"%s\",\"timestamp\":\"%s\",\"message\":\"%s\"}",
                    detail, request.getRequestURI(), LocalDateTime.now().withNano(0), detail));
        };
    }

    /**
     * Lit les roles du client dans le token :
     * "resource_access": { "mediconnect-gateway": { "roles": ["PATIENT"] } }  ->  ROLE_PATIENT
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess == null || !(resourceAccess.get(CLIENT_ID) instanceof Map<?, ?> client)) {
                return List.of();
            }
            Object roles = client.get("roles");
            if (!(roles instanceof Collection<?> list)) {
                return List.of();
            }
            return list.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}
