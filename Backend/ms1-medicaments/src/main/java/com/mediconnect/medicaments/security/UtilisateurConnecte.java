package com.mediconnect.medicaments.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Informations sur l'utilisateur connecte (lues dans le token Keycloak).
 * Un PATIENT ne peut acceder qu'a ses propres donnees.
 */
@Component
public class UtilisateurConnecte {

    /** Convention de demo (meme regle que le front) : patient1 -> P001, patient12 -> P012 */
    private static final Pattern PATIENT = Pattern.compile("^patient(\\d+)$");

    /** Vrai si l'utilisateur est uniquement patient (aucun autre role) */
    public boolean estPatient() {
        Set<String> roles = roles();
        return roles.contains("ROLE_PATIENT")
                && !roles.contains("ROLE_MEDECIN")
                && !roles.contains("ROLE_PHARMACIEN")
                && !roles.contains("ROLE_LABORANTIN")
                && !roles.contains("ROLE_ADMIN");
    }

    /** Code patient de l'utilisateur connecte (ex : P001), vide si ce n'est pas un compte patient */
    public String patientId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return "";
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) return "";
        Matcher m = PATIENT.matcher(username);
        return m.matches() ? String.format("P%03d", Integer.parseInt(m.group(1))) : "";
    }

    /** Leve une 403 si un patient essaie de lire les donnees d'un autre patient */
    public void verifierAcces(String patientIdDeLaRessource) {
        if (estPatient() && !patientId().equals(patientIdDeLaRessource)) {
            throw new AccessDeniedException("Un patient ne peut acceder qu'a ses propres reservations");
        }
    }

    private Set<String> roles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return Set.of();
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }
}
