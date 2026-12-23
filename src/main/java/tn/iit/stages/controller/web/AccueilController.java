package tn.iit.stages.controller.web;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import tn.iit.stages.controller.web.enseignant.DemandesReunionVue;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import tn.iit.stages.controller.web.enseignant.EncadrementVue;
import tn.iit.stages.controller.web.enseignant.ReunionsVue;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccueilController {
    public record RendezVous(long stageId, String etudiant, String objet, LocalDateTime dateHeure) {}

    private final Optional<EncadrementVue> suivi;
    private final Optional<ReunionsVue> agenda;

    private final Optional<DemandesReunionVue> demandes;

    public AccueilController(Optional<EncadrementVue> suivi, Optional<ReunionsVue> agenda,
            Optional<DemandesReunionVue> demandes) {
        this.demandes = demandes;
        this.suivi = suivi;
        this.agenda = agenda;
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/admin")
    public String admin() { return "admin/accueil"; }

    @GetMapping("/enseignant")
    public String enseignant(Authentication auth, Model model) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ENSEIGNANT".equals(a.getAuthority()))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
        if (suivi.isPresent()) {
            String enseignant = auth.getName();
            var stages = suivi.get().lister(enseignant).stream()
                    .filter(s -> enseignant.equals(s.encadrant())).toList();
            demandes.ifPresent(d -> model.addAttribute("demandes", d.enAttente(enseignant).stream()
                    .filter(r -> enseignant.equals(r.encadrant()))
                    .filter(r -> stages.stream().anyMatch(s -> s.id() == r.stageId())).toList()));
            if (agenda.isEmpty()) return "enseignant/accueil";
            String login = auth.getName();
            var maintenant = LocalDateTime.now(ZoneId.of("Africa/Tunis"));
            var prochaines = stages.stream()
                    .flatMap(stage -> agenda.get().lister(login, stage.id()).stream()
                            .filter(r -> r.stageId() == stage.id())
                            .filter(r -> r.etat() == ReunionsVue.Etat.PLANIFIEE)
                            .filter(r -> r.saisie().dateHeure().isAfter(maintenant))
                            .map(r -> new RendezVous(stage.id(), stage.etudiant(),
                                    r.saisie().objet(), r.saisie().dateHeure())))
                    .sorted(Comparator.comparing(RendezVous::dateHeure)).toList();
            model.addAttribute("prochaines", prochaines);
        }
        return "enseignant/accueil";
    }
}

