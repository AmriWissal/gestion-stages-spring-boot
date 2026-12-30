package tn.iit.stages.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Gestionnaire global des exceptions pour les contrôleurs SSR ({@code tn.iit.stages.controller.web}).
 * Rend les vues Thymeleaf {@code error/403}, {@code error/404} et {@code error/500}
 * avec le vrai code HTTP, sans intercepter la validation de formulaire ({@code BindingResult}).
 */
@ControllerAdvice(basePackages = "tn.iit.stages.controller.web")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ModelAndView handleNotFound(RessourceIntrouvableException ex,
            HttpServletRequest request) {
        String message = defaultMessage(ex.getMessage(), "La page demandée est introuvable.");
        return errorView(HttpStatus.NOT_FOUND, "error/404", "Page introuvable", message, request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ModelAndView handleNoResourceFound(NoResourceFoundException ex,
            HttpServletRequest request) {
        return errorView(
                HttpStatus.NOT_FOUND,
                "error/404",
                "Page introuvable",
                "La page demandée est introuvable.",
                request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return errorView(
                HttpStatus.FORBIDDEN,
                "error/403",
                "Accès refusé",
                "Vous n'avez pas les droits nécessaires pour accéder à cette page.",
                request);
    }

    @ExceptionHandler(DoublonException.class)
    public ModelAndView handleDoublon(DoublonException ex, HttpServletRequest request) {
        String message = defaultMessage(ex.getMessage(), "Une ressource identique existe déjà.");
        return errorView(HttpStatus.CONFLICT, "error/500", "Conflit de données", message, request);
    }

    @ExceptionHandler(RegleMetierException.class)
    public ModelAndView handleRegleMetier(RegleMetierException ex, HttpServletRequest request) {
        String message = defaultMessage(ex.getMessage(), "L'opération a été refusée par une règle métier.");
        return errorView(HttpStatus.BAD_REQUEST, "error/500", "Opération refusée", message, request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ModelAndView handleResponseStatus(ResponseStatusException ex,
            HttpServletRequest request) {
        HttpStatusCode status = ex.getStatusCode();
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            return errorView(
                    HttpStatus.NOT_FOUND,
                    "error/404",
                    "Page introuvable",
                    defaultMessage(ex.getReason(), "La page demandée est introuvable."),
                    request);
        }
        if (status.value() == HttpStatus.FORBIDDEN.value()) {
            return errorView(
                    HttpStatus.FORBIDDEN,
                    "error/403",
                    "Accès refusé",
                    defaultMessage(ex.getReason(),
                            "Vous n'avez pas les droits nécessaires pour accéder à cette page."),
                    request);
        }
        if (status.is5xxServerError()) {
            log.error("Erreur SSR {} sur {} {}", status.value(), request.getMethod(),
                    request.getRequestURI(), ex);
            return errorView(
                    status,
                    "error/500",
                    "Erreur interne",
                    "Une erreur interne est survenue. Veuillez réessayer ultérieurement.",
                    request);
        }
        return errorView(
                status,
                "error/500",
                status.value() == HttpStatus.CONFLICT.value() ? "Conflit de données" : "Requête invalide",
                defaultMessage(ex.getReason(), "L'opération n'a pas pu être effectuée."),
                request);
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Erreur SSR inattendue sur {} {}", request.getMethod(),
                request.getRequestURI(), ex);
        return errorView(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "error/500",
                "Erreur interne",
                "Une erreur interne est survenue. Veuillez réessayer ultérieurement.",
                request);
    }

    private ModelAndView errorView(HttpStatusCode status, String viewName, String title,
            String message, HttpServletRequest request) {
        ModelAndView mav = new ModelAndView(viewName);
        mav.setStatus(status);
        mav.addObject("status", status.value());
        mav.addObject("title", title);
        mav.addObject("message", message);
        mav.addObject("path", request.getRequestURI());
        return mav;
    }

    private static String defaultMessage(String candidate, String fallback) {
        return StringUtils.hasText(candidate) ? candidate : fallback;
    }
}
