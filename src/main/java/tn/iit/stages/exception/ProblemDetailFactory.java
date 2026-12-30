package tn.iit.stages.exception;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/**
 * Fabrique unique de {@link ProblemDetail} RFC 9457 partagée entre la sécurité (401/403)
 * et le gestionnaire d'erreurs REST ({@link ApiExceptionHandler}).
 */
public final class ProblemDetailFactory {

    public static final String PROBLEM_TYPE_BASE = "https://gestion-stages.iit.tn/problems/";

    private ProblemDetailFactory() {
    }

    public static ProblemDetail create(HttpStatusCode status, String typeSlug, String title,
            String detail, String instance) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(PROBLEM_TYPE_BASE + typeSlug));
        problem.setTitle(title);
        if (instance != null && !instance.isBlank()) {
            problem.setInstance(URI.create(instance));
        }
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }

    public static ProblemDetail createValidation(String typeSlug, HttpStatusCode status,
            String title, String detail, String instance, Map<String, String> errors) {
        ProblemDetail problem = create(status, typeSlug, title, detail, instance);
        if (errors != null && !errors.isEmpty()) {
            problem.setProperty("errors", errors);
        }
        return problem;
    }
}
