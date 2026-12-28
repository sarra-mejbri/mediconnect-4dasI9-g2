package org.example.rendezvous_mediconnect.api;

import org.example.rendezvous_mediconnect.service.BusinessRuleException;
import org.example.rendezvous_mediconnect.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs au format Problem Details (RFC 9457, application/problem+json) :
 * { "type", "title", "status", "detail", "instance", "timestamp", "message" }.
 * "message" repete "detail" : c'est le champ que le front affiche.
 */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail handleNotFound(NotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail handleBusinessRule(BusinessRuleException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "Règle métier non respectée", exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleConstraint(DataIntegrityViolationException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "Règle métier non respectée",
                "Cette opération entre en conflit avec une donnée existante.", request);
    }

    /** Role insuffisant (@PreAuthorize) ou donnees d'un autre utilisateur */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleAccessDenied(AccessDeniedException exception, HttpServletRequest request) {
        String detail = exception instanceof AuthorizationDeniedException
                ? "Votre rôle ne permet pas cette action"
                : exception.getMessage();
        return problem(HttpStatus.FORBIDDEN, "Accès refusé", detail, request);
    }

    /** @Valid : un message par champ invalide, dans la propriete "champs" */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> champs = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> champs.putIfAbsent(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Données invalides",
                "Un ou plusieurs champs sont invalides", request);
        problem.setProperty("champs", champs);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadable(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Requête illisible",
                "Le corps JSON est mal formé ou contient une valeur inconnue", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail handleBadType(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "La valeur '" + exception.getValue() + "' ne convient pas pour " + exception.getName(), request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ProblemDetail handleMissingParameter(MissingServletRequestParameterException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Paramètre invalide",
                "Le paramètre " + exception.getParameterName() + " est obligatoire", request);
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", LocalDateTime.now(TUNIS).withNano(0).toString());
        problem.setProperty("message", detail);
        return problem;
    }
}
