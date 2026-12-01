package org.example.rendezvous_mediconnect.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class CurrentUser {
    private CurrentUser() {}

    public static String userId(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new AccessDeniedException("Un jeton JWT valide est requis.");
        }
        String userId = jwtAuthentication.getToken().getClaimAsString("userId");
        String patientId = jwtAuthentication.getToken().getClaimAsString("patientId");
        String subject = jwtAuthentication.getToken().getSubject();
        if (userId != null && !userId.isBlank()) return userId;
        if (patientId != null && !patientId.isBlank()) return patientId;
        if (subject != null && !subject.isBlank()) return subject;
        throw new AccessDeniedException("Le JWT doit contenir un identifiant utilisateur (sub ou patientId).");
    }

    public static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role));
    }

    public static void requireRole(Authentication authentication, String... roles) {
        for (String role : roles) {
            if (hasRole(authentication, role)) return;
        }
        throw new AccessDeniedException("Rôle insuffisant pour cette opération.");
    }
}
