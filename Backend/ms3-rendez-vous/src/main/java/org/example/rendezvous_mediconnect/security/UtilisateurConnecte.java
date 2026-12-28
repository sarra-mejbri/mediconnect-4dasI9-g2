package org.example.rendezvous_mediconnect.security;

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
 * Utilisateur connecte, lu dans le token Keycloak (meme convention que MS4 et le front) :
 * patient1 -> P001, medecin1 -> M001. Un PATIENT n'accede qu'a ses propres donnees.
 */
@Component
public class UtilisateurConnecte {

    private static final Pattern PATIENT = Pattern.compile("^patient(\\d{1,9})$");
    private static final Pattern MEDECIN = Pattern.compile("^medecin(\\d{1,9})$");

    /** Vrai si l'utilisateur est uniquement patient */
    public boolean estPatient() {
        Set<String> roles = roles();
        return roles.contains("ROLE_PATIENT")
                && !roles.contains("ROLE_MEDECIN")
                && !roles.contains("ROLE_ADMIN");
    }

    /** Identifiant compare aux rendez-vous : P001 pour un patient, nom d'utilisateur (medecin1) sinon */
    public String identifiant() {
        return estPatient() ? patientId() : username();
    }

    /** Code patient (ex : P001), vide si ce n'est pas un compte patient */
    public String patientId() {
        return code(PATIENT, "P", username(), "");
    }

    /** Code medecin utilise par les autres services : medecin1 -> M001 */
    public static String codeMedecin(String userId) {
        return code(MEDECIN, "M", userId, userId);
    }

    /** 403 si un patient demande ou reserve pour un autre patient */
    public void verifierAcces(String patientId) {
        if (estPatient() && !patientId().equals(patientId)) {
            throw new AccessDeniedException("Vous ne pouvez accéder qu'à vos propres données.");
        }
    }

    /** 403 si un medecin modifie la fiche ou les creneaux d'un autre medecin (l'admin peut tout gerer) */
    public void verifierMedecin(String userId) {
        if (!roles().contains("ROLE_ADMIN") && !username().equals(userId)) {
            throw new AccessDeniedException("Vous ne pouvez gérer que votre fiche et vos créneaux.");
        }
    }

    private static String code(Pattern format, String prefixe, String username, String sinon) {
        Matcher m = format.matcher(username);
        return m.matches() ? String.format("%s%03d", prefixe, Integer.parseInt(m.group(1))) : sinon;
    }

    private String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return "";
        String username = jwt.getClaimAsString("preferred_username");
        return username == null ? "" : username;
    }

    private Set<String> roles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return Set.of();
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }
}
