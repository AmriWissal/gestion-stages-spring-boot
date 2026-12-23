package tn.iit.stages.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/**
 * Point d'entrée d'authentification différencié SSR / API :
 * <ul>
 *   <li>{@code /api/**} : réponse HTTP {@code 401} au format RFC 9457 ({@code application/problem+json}).</li>
 *   <li>Pages SSR : redirection vers {@code /login}.</li>
 * </ul>
 */
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;
    private final LoginUrlAuthenticationEntryPoint ssrDelegate =
            new LoginUrlAuthenticationEntryPoint("/login");

    public RestAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException, ServletException {
        if (ProblemDetailSupport.isApiRequest(request)) {
            ProblemDetailSupport.writeProblemDetail(
                    response,
                    request,
                    HttpStatus.UNAUTHORIZED,
                    "unauthorized",
                    "Authentification requise",
                    "Vous devez être authentifié pour accéder à cette ressource.",
                    objectMapper);
            return;
        }
        ssrDelegate.commence(request, response, authException);
    }
}
