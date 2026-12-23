package tn.iit.stages.controller.web.admin;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class StatistiquesController {
    private final Optional<StatistiquesVue> service;

    public StatistiquesController(Optional<StatistiquesVue> service) {
        this.service = service;
    }

    @GetMapping("/admin/statistiques")
    public String afficher(Authentication auth, Model model) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        model.addAttribute("pageStatistiques", true);
        service.map(StatistiquesVue::consulter).ifPresent(t -> model.addAttribute("stats", t));
        return "admin/statistiques";
    }
}
