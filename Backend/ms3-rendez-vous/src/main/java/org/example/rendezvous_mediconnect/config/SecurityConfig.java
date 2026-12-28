package org.example.rendezvous_mediconnect.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Securite de MS3 (resource server OAuth2 / Keycloak).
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
                        // Tout le reste : token obligatoire (roles verifies par @PreAuthorize)
                        .anyRequest().authenticated()
                )
                // 401 et 403 decides par Spring Security : meme format Problem Details que le reste de l'API
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(nonAuthentifie())
                        .accessDeniedHandler(accesRefuse()))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(nonAuthentifie())
                        .accessDeniedHandler(accesRefuse())
                );
        return http.build();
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

    /** 401 : token absent, expire ou invalide */
    private AuthenticationEntryPoint nonAuthentifie() {
        return (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            ecrireProbleme(response, 401, "Non authentifié",
                    "Token absent ou invalide : connectez-vous avec Keycloak", request.getRequestURI());
        };
    }

    /** 403 : token valide mais role insuffisant */
    private AccessDeniedHandler accesRefuse() {
        return (request, response, ex) -> ecrireProbleme(response, 403, "Accès refusé",
                "Votre rôle ne permet pas cette action", request.getRequestURI());
    }

    /** Meme format que GlobalExceptionHandler : application/problem+json (RFC 9457) */
    private static void ecrireProbleme(HttpServletResponse response, int status, String titre,
                                       String detail, String instance) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json;charset=UTF-8");
        response.getWriter().write(String.format(
                "{\"type\":\"about:blank\",\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\",\"instance\":\"%s\",\"timestamp\":\"%s\",\"message\":\"%s\"}",
                titre, status, detail, instance, LocalDateTime.now().withNano(0), detail));
    }
}
