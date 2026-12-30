package tn.iit.stages.controller.web.enseignant;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/enseignant/stages")
public class EncadrementController {
    private final Optional<EncadrementVue> service;

    private final Optional<SuiviPedagogiqueVue> pedagogie;

    private final Optional<DemandesReunionVue> demandes;

    public EncadrementController(Optional<EncadrementVue> service,
            Optional<SuiviPedagogiqueVue> pedagogie, Optional<DemandesReunionVue> demandes) {
        this.demandes = demandes;
        this.pedagogie = pedagogie;
        this.service = service;
    }

    private String identifiant(Authentication utilisateur) {
        if (utilisateur == null || !utilisateur.isAuthenticated()
                || utilisateur.getAuthorities().stream()
                    .noneMatch(a -> "ROLE_ENSEIGNANT".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return utilisateur.getName();
    }

    private EncadrementVue suivi() {
        return service.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Suivi indisponible"));
    }

    @GetMapping
    public String liste(Authentication utilisateur, Model model) {
        String login = identifiant(utilisateur);
        model.addAttribute("stages", suivi().lister(login).stream()
                .filter(s -> login.equals(s.encadrant())).toList());
        return "enseignant/stages/liste";
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable("id") long id, Authentication utilisateur, Model model) {
        String login = identifiant(utilisateur);
        var fiche = suivi().consulter(login, id)
                .filter(f -> f.stage().id() == id && login.equals(f.stage().encadrant()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("fiche", fiche);
        demandes.ifPresent(d -> model.addAttribute("demandes", d.enAttente(login).stream()
                .filter(r -> r.stageId() == id && login.equals(r.encadrant())).toList()));
        pedagogie.ifPresent(p -> model.addAttribute("etapesSuivi", p.etapes(id, login)));
        return "enseignant/stages/fiche";
    }
}
