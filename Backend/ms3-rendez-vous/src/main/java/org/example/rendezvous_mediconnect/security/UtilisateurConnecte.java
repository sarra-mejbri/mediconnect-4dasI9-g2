package org.example.rendezvous_mediconnect.security;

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
 * Identite metier lue dans le token Keycloak (meme convention que MS4 et le front).
 * patient1 -> P001, medecin1 -> M001. On n'utilise pas le subject UUID.
 */
@Component
public class UtilisateurConnecte {

    private static final Pattern PATIENT = Pattern.compile("^patient(\\d+)$");
    private static final Pattern MEDECIN = Pattern.compile("^medecin(\\d+)$");

    public boolean estPatient() {
        Set<String> roles = roles();
        return roles.contains("ROLE_PATIENT")
                && !roles.contains("ROLE_MEDECIN")
                && !roles.contains("ROLE_PHARMACIEN")
                && !roles.contains("ROLE_ADMIN");
    }

    public boolean estMedecin() {
        Set<String> roles = roles();
        return roles.contains("ROLE_MEDECIN") && !roles.contains("ROLE_ADMIN");
    }

    public boolean estAdmin() {
        return roles().contains("ROLE_ADMIN");
    }

    /** Code patient (ex. P001), vide si le compte n'est pas patientN. */
    public String patientId() {
        return code(username(), PATIENT, "P");
    }

    /** Code medecin (ex. M001), vide si le compte n'est pas medecinN. */
    public String medecinId() {
        return code(username(), MEDECIN, "M");
    }

    /** preferred_username Keycloak (patient1, medecin1). */
    public String username() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return "";
        String username = jwt.getClaimAsString("preferred_username");
        return username == null ? "" : username;
    }

    /** medecin1 -> M001. Une valeur deja au format M001 est conservee. */
    public static String toMedecinCode(String userId) {
        if (userId == null || userId.isBlank()) return "";
        String code = code(userId, MEDECIN, "M");
        return code.isBlank() ? userId : code;
    }

    private static String code(String valeur, Pattern pattern, String prefixe) {
        if (valeur == null || valeur.isBlank()) return "";
        Matcher matcher = pattern.matcher(valeur.trim());
        if (!matcher.matches()) return "";
        return String.format("%s%03d", prefixe, Integer.parseInt(matcher.group(1)));
    }

    private Set<String> roles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return Set.of();
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }
}
