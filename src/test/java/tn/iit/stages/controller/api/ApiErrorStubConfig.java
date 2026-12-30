package tn.iit.stages.controller.api;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;

/**
 * Contrôleur factice limité aux tests pour activer {@code @RestControllerAdvice}
 * ciblant {@code tn.iit.stages.controller.api} sans polluer {@code src/main/java}.
 */
@TestConfiguration
public class ApiErrorStubConfig {

    public record Payload(
            @NotBlank(message = "Le titre est obligatoire.")
            @Size(min = 3, message = "Le titre doit contenir au moins 3 caractères.")
            String titre,
            @NotBlank(message = "L'adresse e-mail est obligatoire.")
            @Email(message = "Format d'adresse e-mail invalide.")
            String email) {}

    @RestController
    @RequestMapping("/api/etudiant/test-erreurs")
    @Validated
    public static class StubApiErrorController {

        @PostMapping("/validation")
        String validation(@Valid @RequestBody Payload payload) {
            return "ok";
        }

        @GetMapping("/contrainte")
        String contrainte() {
            throw new ConstraintViolationException(Set.of());
        }

        @GetMapping("/type/{id}")
        String type(@PathVariable("id") long id) {
            return String.valueOf(id);
        }

        @GetMapping("/param-obligatoire")
        String paramObligatoire(@RequestParam("filtre") String filtre) {
            return filtre;
        }

        @GetMapping("/regle-metier")
        String regleMetier() {
            throw new RegleMetierException("La date de fin doit être postérieure à la date de début.");
        }

        @GetMapping("/introuvable")
        String introuvable() {
            throw new RessourceIntrouvableException("Stage introuvable.");
        }

        @GetMapping("/doublon")
        String doublon() {
            throw new DoublonException("email", "Cette adresse e-mail est déjà utilisée.");
        }

        @GetMapping("/integrite")
        String integrite() {
            throw new DataIntegrityViolationException(
                    "could not execute statement; SQL [insert into etudiant]; constraint [UK_ETUDIANT_EMAIL]");
        }

        @GetMapping("/refuse")
        String refuse() {
            throw new AccessDeniedException("Accès interdit par @PreAuthorize");
        }

        @GetMapping("/response-status")
        String responseStatus() {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Réunion déjà clôturée.");
        }

        @GetMapping("/erreur-inattendue")
        String erreurInattendue() {
            throw new RuntimeException("SECRET_INTERNAL_DATABASE_FAILURE");
        }
    }
}
