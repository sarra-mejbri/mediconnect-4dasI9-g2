package com.mediconnect.ms2.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs renvoyees au format Problem Details (RFC 9457, type application/problem+json) :
 * { "type", "title", "status", "detail", "instance", "timestamp", "message" }.
 * "message" repete "detail" : c'est le champ que le front affiche.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail notFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage(), request);
    }

    /** Regle metier : multiplicites du diagramme de classes */
    @ExceptionHandler(ConflictException.class)
    public ProblemDetail conflict(ConflictException ex, HttpServletRequest request) {
        return probleme(HttpStatus.CONFLICT, "Règle métier non respectée", ex.getMessage(), request);
    }

    /** Patient qui demande les donnees d'un autre patient, ou role insuffisant (@PreAuthorize) */
    @ExceptionHandler({AccesRefuseException.class, AccessDeniedException.class})
    public ProblemDetail accesRefuse(RuntimeException ex, HttpServletRequest request) {
        String detail = ex instanceof AccesRefuseException
                ? ex.getMessage()
                : "Votre rôle ne permet pas cette action";
        return probleme(HttpStatus.FORBIDDEN, "Accès refusé", detail, request);
    }

    /** @Valid : un message par champ invalide, dans la propriete "champs" */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> champs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> champs.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, "Données invalides",
                "Un ou plusieurs champs sont invalides", request);
        pd.setProperty("champs", champs);
        return pd;
    }

    /** JSON mal forme, date ou valeur d'enum inconnue (ex. "statut":"AUTRE") */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail illisible(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return probleme(HttpStatus.BAD_REQUEST, "Requête illisible",
                "Le corps JSON est mal formé ou contient une valeur inconnue", request);
    }

    /** Ex. /api/labs/abc au lieu d'un nombre */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail mauvaisType(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return probleme(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "La valeur '" + ex.getValue() + "' ne convient pas pour " + ex.getName(), request);
    }

    /** Ex. POST /api/lab-requests sans ?laboratoireId= */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail parametreManquant(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return probleme(HttpStatus.BAD_REQUEST, "Paramètre manquant",
                "Le paramètre '" + ex.getParameterName() + "' est obligatoire", request);
    }

    private ProblemDetail probleme(HttpStatus status, String titre, String detail, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(titre);
        pd.setInstance(URI.create(request.getRequestURI()));
        pd.setProperty("timestamp", LocalDateTime.now().withNano(0).toString());
        pd.setProperty("message", detail);
        return pd;
    }
}
