package tn.iit.stages.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.function.Supplier;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

/**
 * Gestionnaire CSRF hybride recommandé par Spring Security 6 pour combiner
 * formulaires SSR (Thymeleaf, jeton masqué XOR) et appels CSR ({@code fetch}
 * avec en-tête {@code X-XSRF-TOKEN} issu du cookie {@code XSRF-TOKEN}).
 */
final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {

    private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
    private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            Supplier<CsrfToken> csrfToken) {
        /*
         * Toujours appliquer XorCsrfTokenRequestAttributeHandler pour protéger les
         * jetons rendus dans les formulaires HTML (protection BREACH).
         */
        this.xor.handle(request, response, csrfToken);
        /*
         * Souscrire au jeton différé afin qu'un cookie XSRF-TOKEN soit émis dès la
         * première réponse lorsque le jeton change ou est absent.
         */
        csrfToken.get();
    }

    @Override
    public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
        String headerValue = request.getHeader(csrfToken.getHeaderName());
        return (StringUtils.hasText(headerValue) ? this.plain : this.xor)
                .resolveCsrfTokenValue(request, csrfToken);
    }
}
