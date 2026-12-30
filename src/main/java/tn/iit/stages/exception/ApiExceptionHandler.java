package tn.iit.stages.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Gestionnaire global des exceptions pour l'API REST ({@code tn.iit.stages.controller.api}).
 * Produit des réponses RFC 9457 ({@code application/problem+json}) sans exposer de détails techniques.
 */
@RestControllerAdvice(basePackages = "tn.iit.stages.controller.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            String message = defaultMessage(fieldError.getDefaultMessage(), "Valeur invalide.");
            errors.merge(fieldError.getField(), message, ApiExceptionHandler::joinMessages);
        }
        for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
            String message = defaultMessage(objectError.getDefaultMessage(), "Valeur invalide.");
            errors.merge(objectError.getObjectName(), message, ApiExceptionHandler::joinMessages);
        }
        return build(
                HttpStatus.BAD_REQUEST,
                "validation-error",
                "Données invalides",
                "Un ou plusieurs champs sont invalides.",
                request,
                errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex,
            HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String path = violation.getPropertyPath().toString();
            String message = defaultMessage(violation.getMessage(), "Valeur invalide.");
            errors.merge(path, message, ApiExceptionHandler::joinMessages);
        }
        return build(
                HttpStatus.BAD_REQUEST,
                "validation-error",
                "Données invalides",
                "Un ou plusieurs paramètres sont invalides.",
                request,
                errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        log.debug("Corps JSON illisible sur {}", request.getRequestURI(), ex);
        return build(
                HttpStatus.BAD_REQUEST,
                "bad-request",
                "Requête invalide",
                "Le corps de la requête JSON est invalide ou illisible.",
                request,
                null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        String detail = "Le paramètre '" + ex.getName() + "' a un format invalide.";
        return build(HttpStatus.BAD_REQUEST, "bad-request", "Requête invalide", detail, request, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> handleMissingParameter(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        String detail = "Le paramètre obligatoire '" + ex.getParameterName() + "' est manquant.";
        return build(HttpStatus.BAD_REQUEST, "bad-request", "Requête invalide", detail, request, null);
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<ProblemDetail> handleRegleMetier(RegleMetierException ex,
            HttpServletRequest request) {
        String detail = defaultMessage(ex.getMessage(), "L'opération est refusée par une règle métier.");
        if (ex.getRegle() == Regle.DEMANDE_DEJA_EN_ATTENTE
                || ex.getRegle() == Regle.DEMANDE_DEJA_TRAITEE
                || ex.getRegle() == Regle.CRENEAU_OCCUPE) {
            return build(HttpStatus.CONFLICT, "conflict", "Conflit", detail, request, null);
        }
        return build(
                HttpStatus.BAD_REQUEST,
                "business-rule",
                "Règle métier non respectée",
                detail,
                request,
                null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException ex,
            HttpServletRequest request) {
        log.debug("Argument invalide sur {}", request.getRequestURI(), ex);
        return build(
                HttpStatus.BAD_REQUEST,
                "bad-request",
                "Requête invalide",
                "La requête contient une valeur invalide.",
                request,
                null);
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(RessourceIntrouvableException ex,
            HttpServletRequest request) {
        String detail = defaultMessage(ex.getMessage(), "La ressource demandée est introuvable.");
        return build(HttpStatus.NOT_FOUND, "not-found", "Ressource introuvable", detail, request, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoResourceFound(NoResourceFoundException ex,
            HttpServletRequest request) {
        return build(
                HttpStatus.NOT_FOUND,
                "not-found",
                "Ressource introuvable",
                "La ressource demandée est introuvable.",
                request,
                null);
    }

    @ExceptionHandler(DoublonException.class)
    public ResponseEntity<ProblemDetail> handleDoublon(DoublonException ex,
            HttpServletRequest request) {
        String detail = defaultMessage(ex.getMessage(), "Une ressource identique existe déjà.");
        Map<String, String> errors = StringUtils.hasText(ex.getChamp())
                ? Map.of(ex.getChamp(), detail)
                : null;
        return build(HttpStatus.CONFLICT, "conflict", "Conflit de données", detail, request, errors);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex,
            HttpServletRequest request) {
        log.warn("Violation d'intégrité sur {}", request.getRequestURI(), ex);
        return build(
                HttpStatus.CONFLICT,
                "conflict",
                "Conflit de données",
                "L'opération viole une contrainte d'intégrité des données.",
                request,
                null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex,
            HttpServletRequest request) {
        return build(
                HttpStatus.FORBIDDEN,
                "forbidden",
                "Accès refusé",
                "Vous n'avez pas les droits nécessaires pour accéder à cette ressource.",
                request,
                null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(ResponseStatusException ex,
            HttpServletRequest request) {
        HttpStatusCode status = ex.getStatusCode();
        if (status.is5xxServerError()) {
            log.error("Erreur {} sur {} {}", status.value(), request.getMethod(),
                    request.getRequestURI(), ex);
            return build(
                    status,
                    "internal-error",
                    "Erreur interne",
                    "Une erreur interne est survenue. Veuillez réessayer ultérieurement.",
                    request,
                    null);
        }
        String slug = slugFor(status);
        String title = titleFor(status);
        String detail = defaultMessage(ex.getReason(), title + ".");
        return build(status, slug, title, detail, request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex,
            HttpServletRequest request) {
        log.error("Erreur REST inattendue sur {} {}", request.getMethod(),
                request.getRequestURI(), ex);
        return build(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "internal-error",
                "Erreur interne",
                "Une erreur interne est survenue. Veuillez réessayer ultérieurement.",
                request,
                null);
    }

    private ResponseEntity<ProblemDetail> build(HttpStatusCode status, String typeSlug,
            String title, String detail, HttpServletRequest request, Map<String, String> errors) {
        ProblemDetail body = errors == null
                ? ProblemDetailFactory.create(status, typeSlug, title, detail, request.getRequestURI())
                : ProblemDetailFactory.createValidation(
                        typeSlug, status, title, detail, request.getRequestURI(), errors);
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    private static String joinMessages(String existing, String next) {
        return existing.equals(next) ? existing : existing + " ; " + next;
    }

    private static String defaultMessage(String candidate, String fallback) {
        return StringUtils.hasText(candidate) ? candidate : fallback;
    }

    private static String slugFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "bad-request";
            case 401 -> "unauthorized";
            case 403 -> "forbidden";
            case 404 -> "not-found";
            case 409 -> "conflict";
            default -> "http-error";
        };
    }

    private static String titleFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requête invalide";
            case 401 -> "Authentification requise";
            case 403 -> "Accès refusé";
            case 404 -> "Ressource introuvable";
            case 409 -> "Conflit de données";
            default -> "Erreur HTTP";
        };
    }
}
