package tn.iit.stages.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

/**
 * Utilitaires communs pour écrire des réponses d'erreur RFC 9457
 * ({@code application/problem+json}) sur les routes {@code /api/**}.
 */
final class ProblemDetailSupport {

    private static final String PROBLEM_TYPE_BASE = "https://gestion-stages.iit.tn/problems/";

    private ProblemDetailSupport() {
    }

    static boolean isApiRequest(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = (contextPath != null && !contextPath.isEmpty()
                && requestUri.startsWith(contextPath))
                ? requestUri.substring(contextPath.length())
                : requestUri;
        return "/api".equals(path) || path.startsWith("/api/");
    }

    static void writeProblemDetail(HttpServletResponse response, HttpServletRequest request,
            HttpStatus status, String typeSlug, String title, String detail,
            ObjectMapper objectMapper) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(PROBLEM_TYPE_BASE + typeSlug));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now().toString());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
