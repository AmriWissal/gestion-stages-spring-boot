package tn.iit.stages.controller.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;

/**
 * Contrôleur factice limité aux tests pour activer {@code @ControllerAdvice}
 * ciblant {@code tn.iit.stages.controller.web} sans polluer {@code src/main/java}.
 */
@TestConfiguration
public class WebErrorStubConfig {

    public static class FormulaireStub {
        @NotBlank(message = "Champ requis")
        private String nom;

        public String getNom() {
            return nom;
        }

        public void setNom(String nom) {
            this.nom = nom;
        }
    }

    @Controller
    @RequestMapping("/admin/test-erreurs")
    public static class StubWebErrorController {

        @GetMapping("/introuvable")
        String introuvable() {
            throw new RessourceIntrouvableException("Dossier étudiant introuvable.");
        }

        @GetMapping("/refuse")
        String refuse() {
            throw new AccessDeniedException("Accès refusé par @PreAuthorize");
        }

        @GetMapping("/response-status-404")
        String responseStatus404() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Stage introuvable.");
        }

        @GetMapping("/response-status-403")
        String responseStatus403() {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        @GetMapping("/doublon")
        String doublon() {
            throw new DoublonException("matricule", "Ce matricule existe déjà.");
        }

        @GetMapping("/regle-metier")
        String regleMetier() {
            throw new RegleMetierException("Opération non autorisée.");
        }

        @GetMapping("/erreur-inattendue")
        String erreurInattendue() {
            throw new RuntimeException("SECRET_SSR_INTERNAL_CRASH");
        }

        @PostMapping("/formulaire")
        @ResponseBody
        String formulaire(@Valid @ModelAttribute("form") FormulaireStub form, BindingResult binding) {
            return binding.hasErrors() ? "binding-errors-preserved" : "ok";
        }
    }
}
