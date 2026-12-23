package tn.iit.stages.controller.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Après la connexion, envoie chaque utilisateur vers l'accueil de son rôle. */
@Controller
public class RedirectionController {

    @GetMapping("/")
    public String accueilDuRole(HttpServletRequest request) {
        if (request.isUserInRole("ADMIN")) {
            return "redirect:/admin";
        }
        if (request.isUserInRole("ENSEIGNANT")) {
            return "redirect:/enseignant";
        }
        if (request.isUserInRole("ETUDIANT")) {
            // Front CSR servi depuis static/etudiant (ticket #31)
            return "redirect:/etudiant/index.html";
        }
        return "redirect:/login";
    }
}
