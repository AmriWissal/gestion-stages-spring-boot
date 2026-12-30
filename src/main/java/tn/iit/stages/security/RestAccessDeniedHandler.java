package tn.iit.stages.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;

/**
 * Gestionnaire d'accès refusé différencié SSR / API :
 * <ul>
 *   <li>{@code /api/**} : réponse HTTP {@code 403} au format RFC 9457 ({@code application/problem+json}).</li>
 *   <li>Pages SSR : délégation standard HTTP {@code 403} (compatible avec {@code templates/error/403.html}).</li>
 * </ul>
 */
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final AccessDeniedHandlerImpl ssrDelegate = new AccessDeniedHandlerImpl();

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException, ServletException {
        if (ProblemDetailSupport.isApiRequest(request)) {
            String detail = (accessDeniedException instanceof CsrfException)
                    ? "Jeton CSRF absent ou invalide."
                    : "Vous n'avez pas les droits nécessaires pour accéder à cette ressource.";
            ProblemDetailSupport.writeProblemDetail(
                    response,
                    request,
                    HttpStatus.FORBIDDEN,
                    "forbidden",
                    "Accès refusé",
                    detail,
                    objectMapper);
            return;
        }
        ssrDelegate.handle(request, response, accessDeniedException);
    }
}
