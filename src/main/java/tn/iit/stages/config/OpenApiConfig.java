package tn.iit.stages.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration OpenAPI 3 / Swagger UI pour l'API REST de l'espace étudiant (CSR).
 */
@Configuration
public class OpenApiConfig {

    public static final String SESSION_SCHEME = "sessionCookie";
    public static final String CSRF_SCHEME = "csrfHeader";

    @Bean
    public OpenAPI gestionStagesOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Gestion des stages — IIT")
                        .version("1.0.0")
                        .description("""
                                API REST dédiée au front JavaScript (CSR) de l'espace étudiant.
                                Authentification par session HTTP (`JSESSIONID`) avec rôle `ROLE_ETUDIANT` \
                                (identité extraite uniquement du `Principal`).
                                Les requêtes de modification (`POST`, `PUT`, `PATCH`, `DELETE`) exigent \
                                le jeton CSRF transmis via l'en-tête `X-XSRF-TOKEN` (lu depuis le cookie \
                                non-HttpOnly `XSRF-TOKEN`).
                                Toutes les erreurs suivent le standard RFC 9457 (`ProblemDetail`, \
                                `Content-Type: application/problem+json`).
                                """)
                        .contact(new Contact()
                                .name("Institut International de Technologie (IIT)")))
                .addSecurityItem(new SecurityRequirement().addList(SESSION_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(SESSION_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")
                                .description("Cookie de session Spring Security (rôle ROLE_ETUDIANT requis)."))
                        .addSecuritySchemes(CSRF_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-XSRF-TOKEN")
                                .description("Jeton CSRF lu depuis le cookie XSRF-TOKEN pour les opérations d'écriture.")));
    }
}
