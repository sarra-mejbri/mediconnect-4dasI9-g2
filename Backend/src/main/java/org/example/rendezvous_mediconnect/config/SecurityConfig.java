package org.example.rendezvous_mediconnect.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info",
                                "/actuator/metrics", "/actuator/metrics/**").permitAll()
                        .requestMatchers("/actuator/loggers/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRolesConverter());
        return converter;
    }

    private static final class KeycloakRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Object realmAccessClaim = jwt.getClaims().get("realm_access");
            if (realmAccessClaim instanceof Map<?, ?> realmAccess) {
                addRoles(authorities, realmAccess.get("roles"));
            }
            Object resourceAccessClaim = jwt.getClaims().get("resource_access");
            if (resourceAccessClaim instanceof Map<?, ?> resourceAccess) {
                resourceAccess.values().forEach(client -> {
                    if (client instanceof Map<?, ?> clientClaims) addRoles(authorities, clientClaims.get("roles"));
                });
            }
            addRoles(authorities, jwt.getClaims().get("roles"));
            return authorities;
        }

        private void addRoles(Collection<GrantedAuthority> authorities, Object rawRoles) {
            if (!(rawRoles instanceof Collection<?> roles)) return;
            for (Object rawRole : roles) {
                if (!(rawRole instanceof String role)) continue;
                String normalized = role.trim().toUpperCase(Locale.ROOT);
                switch (normalized) {
                    case "PATIENT" -> authorities.add(new SimpleGrantedAuthority("ROLE_PATIENT"));
                    case "DOCTOR", "MEDECIN", "MÉDECIN" -> authorities.add(new SimpleGrantedAuthority("ROLE_DOCTOR"));
                    case "ADMIN" -> authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                    default -> { }
                }
            }
        }
    }
}
