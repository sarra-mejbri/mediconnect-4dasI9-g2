package tn.esprit.mediconnect.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Securite de la Gateway (resource server OAuth2 / Keycloak).
 * Toute requete metier doit porter un token JWT valide du realm "mediconnect".
 * Les roles fins (PATIENT, MEDECIN...) sont controles dans chaque microservice (@PreAuthorize).
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** Nom du client Keycloak dont on lit les roles */
    private static final String CLIENT_ID = "mediconnect-gateway";

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        // Acces libre : Eureka, Actuator et Swagger unifie
                        .pathMatchers("/eureka/**", "/actuator/**").permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs/**", "/*/v3/api-docs").permitAll()
                        // Tout le reste : token obligatoire (un des 5 roles MediConnect)
                        .anyExchange().hasAnyRole("PATIENT", "MEDECIN", "PHARMACIEN", "LABORANTIN", "ADMIN")
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter()))
                );
        return http.build();
    }

    /**
     * Lit les roles du client dans le token :
     * "resource_access": { "mediconnect-gateway": { "roles": ["PATIENT"] } }  ->  ROLE_PATIENT
     */
    @Bean
    public ReactiveJwtAuthenticationConverter jwtConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess == null || !(resourceAccess.get(CLIENT_ID) instanceof Map<?, ?> client)) {
                return Flux.empty();
            }
            Object roles = client.get("roles");
            if (!(roles instanceof Collection<?> list)) {
                return Flux.empty();
            }
            List<GrantedAuthority> authorities = list.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
            return Flux.fromIterable(authorities);
        });
        return converter;
    }
}
