package com.mediconnect.medicaments.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;

/**
 * Erreurs renvoyees au format Problem Details (RFC 9457, type application/problem+json) :
 * { "type", "title", "status", "detail", "instance", "timestamp", "message" }.
 * "message" repete "detail" : c'est le champ affiche par le front.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Erreurs levees par les services : 400 (quantite), 404 (introuvable), 409 (regle metier) */
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail erreurMetier(ResponseStatusException ex, HttpServletRequest request) {
        String titre = switch (ex.getStatusCode().value()) {
            case 400 -> "Données invalides";
            case 404 -> "Ressource introuvable";
            case 409 -> "Règle métier non respectée";
            default -> "Erreur";
        };
        return probleme(ex.getStatusCode(), titre, ex.getReason(), request);
    }

    /** Role insuffisant (@PreAuthorize) ou patient qui demande les donnees d'un autre patient */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail accesRefuse(AccessDeniedException ex, HttpServletRequest request) {
        return probleme(HttpStatus.FORBIDDEN, "Accès refusé",
                "Vous n'avez pas le droit d'effectuer cette action", request);
    }

    /** JSON mal forme ou valeur inconnue */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail illisible(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return probleme(HttpStatus.BAD_REQUEST, "Requête illisible",
                "Le corps JSON est mal formé ou contient une valeur inconnue", request);
    }

    /** Ex. /api/medications/get/abc au lieu d'un nombre, ou statut de reservation inconnu */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail mauvaisType(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return probleme(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "La valeur '" + ex.getValue() + "' ne convient pas pour " + ex.getName(), request);
    }

    private ProblemDetail probleme(HttpStatusCode status, String titre, String detail, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(titre);
        pd.setInstance(URI.create(request.getRequestURI()));
        pd.setProperty("timestamp", LocalDateTime.now().withNano(0).toString());
        pd.setProperty("message", detail);
        return pd;
    }
}
