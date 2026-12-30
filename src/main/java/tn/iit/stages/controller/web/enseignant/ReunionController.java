package tn.iit.stages.controller.web.enseignant;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import static tn.iit.stages.controller.web.enseignant.ReunionsVue.*;

@Controller
@RequestMapping("/enseignant/reunions")
public class ReunionController {
    private final Optional<EncadrementVue> suivi;
    private final Optional<ReunionsVue> agenda;

    public ReunionController(Optional<EncadrementVue> suivi, Optional<ReunionsVue> agenda) {
        this.suivi = suivi;
        this.agenda = agenda;
    }

    public record Formulaire(
        @NotBlank(message="Objet obligatoire.")
        @Size(max=255, message="L’objet ne doit pas dépasser 255 caractères.") String objet,
        @Size(max=4000, message="L’ordre du jour ne doit pas dépasser 4 000 caractères.") String ordreDuJour,
        @NotNull(message="Date et heure obligatoires.")
        @DateTimeFormat(pattern="yyyy-MM-dd'T'HH:mm") LocalDateTime dateHeure,
        @NotNull(message="Durée obligatoire.")
        @Min(value=1, message="La durée doit être d’au moins 1 minute.")
        @Max(value=1440, message="La durée ne doit pas dépasser 1 440 minutes.") Integer dureeMinutes,
        @Size(max=255, message="Le lieu ne doit pas dépasser 255 caractères.") String lieu,
        @Size(max=2048, message="Le lien ne doit pas dépasser 2 048 caractères.") String lienVisio) {}

    private record Acces(String login, EncadrementVue.Resume stage, ReunionsVue service) {
        List<Reunion> reunions() {
            return service.lister(login, stage.id()).stream()
                    .filter(r -> r.stageId() == stage.id())
                    .sorted(Comparator.comparing(r -> r.saisie().dateHeure())).toList();
        }
        Reunion lire(long id) {
            return reunions().stream().filter(r -> r.id() == id).findFirst()
                    .orElseThrow(ReunionController::absent);
        }
    }

    private static ResponseStatusException absent() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private String login(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ENSEIGNANT".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return auth.getName();
    }

    private List<EncadrementVue.Resume> stages(String login) {
        return suivi.orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
                .lister(login).stream().filter(s -> login.equals(s.encadrant())).toList();
    }

    private Acces acces(Authentication auth, long stageId) {
        String login = login(auth);
        var stage = stages(login).stream().filter(s -> s.id() == stageId).findFirst()
                .orElseThrow(ReunionController::absent);
        return new Acces(login, stage, agenda.orElseThrow(
                () -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE)));
    }

    @GetMapping
    public String accueil(Authentication auth, Model model) {
        String utilisateur = login(auth);
        boolean disponible = suivi.isPresent() && agenda.isPresent();
        model.addAttribute("disponible", disponible);
        if (disponible) model.addAttribute("stages", stages(utilisateur));
        return "enseignant/reunions/accueil";
    }

    @GetMapping("/{stageId}")
    public String liste(@PathVariable("stageId") long stageId, Authentication auth, Model model) {
        var a = acces(auth, stageId);
        model.addAttribute("stage", a.stage());
        model.addAttribute("reunions", a.reunions());
        return "enseignant/reunions/liste";
    }

    private String formulaire(Acces a, Long id, Model model) {
        model.addAttribute("stage", a.stage());
        model.addAttribute("modification", id != null);
        model.addAttribute("destination", "/enseignant/reunions/" + a.stage().id()
                + (id == null ? "/nouvelle" : "/" + id + "/modifier"));
        return "enseignant/reunions/formulaire";
    }

    @GetMapping({"/{stageId}/nouvelle", "/{stageId}/{id}/modifier"})
    public String editer(@PathVariable("stageId") long stageId,
            @PathVariable(value="id", required=false) Long id, Authentication auth, Model model) {
        var a = acces(auth, stageId);
        Formulaire f = new Formulaire("", "", null, 30, "", "");
        if (id != null) {
            var r = a.lire(id);
            if (r.etat() != Etat.PLANIFIEE) throw new ResponseStatusException(HttpStatus.CONFLICT);
            var s = r.saisie();
            f = new Formulaire(s.objet(), s.ordreDuJour(), s.dateHeure(), s.dureeMinutes(),
                    s.lieu(), s.lienVisio());
        }
        model.addAttribute("formulaire", f);
        return formulaire(a, id, model);
    }

    private static boolean valide(String lien) {
        try {
            var uri = URI.create(lien);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getUserInfo() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static String message(Resultat resultat) {
        return switch (resultat) {
            case CONFLIT -> "Ce créneau chevauche une autre réunion.";
            case ETAT_INVALIDE -> "Cette réunion ne peut plus être modifiée.";
            case DATE_INVALIDE -> "Date incompatible avec cette opération.";
            case ABSENT -> throw absent();
            case OK -> "Modification enregistrée.";
        };
    }

    private String retour(long stageId, Resultat resultat, String succes, RedirectAttributes flash) {
        if (resultat == Resultat.OK) flash.addFlashAttribute("success", succes);
        else flash.addFlashAttribute("error", message(resultat));
        return "redirect:/enseignant/reunions/" + stageId;
    }

    @PostMapping({"/{stageId}/nouvelle", "/{stageId}/{id}/modifier"})
    public String sauver(@PathVariable("stageId") long stageId,
            @PathVariable(value="id", required=false) Long id, Authentication auth,
            @Valid @ModelAttribute("formulaire") Formulaire f, BindingResult erreurs,
            Model model, RedirectAttributes flash) {
        var a = acces(auth, stageId);
        if (id != null && a.lire(id).etat() != Etat.PLANIFIEE)
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        String lieu = Objects.toString(f.lieu(), "").strip();
        String lien = Objects.toString(f.lienVisio(), "").strip();
        if (lieu.isEmpty() && lien.isEmpty())
            erreurs.reject("lieu", "Indiquez un lieu ou un lien de visioconférence.");
        if (!lien.isEmpty() && !valide(lien))
            erreurs.reject("lien", "Utilisez un lien HTTPS valide.");
        if (erreurs.hasErrors()) return formulaire(a, id, model);
        var saisie = new Saisie(f.objet().strip(), f.ordreDuJour(), f.dateHeure(),
                f.dureeMinutes(), lieu, lien);
        var resultat = id == null ? a.service().planifier(a.login(), stageId, saisie)
                : a.service().modifier(a.login(), stageId, id, saisie);
        if (resultat != Resultat.OK) {
            erreurs.reject("agenda", message(resultat));
            return formulaire(a, id, model);
        }
        return retour(stageId, resultat, id == null ? "Réunion planifiée." : "Réunion modifiée.", flash);
    }

    @PostMapping("/{stageId}/{id}/annuler")
    public String annuler(@PathVariable("stageId") long stageId, @PathVariable("id") long id,
            Authentication auth, RedirectAttributes flash) {
        var a = acces(auth, stageId);
        a.lire(id);
        return retour(stageId, a.service().annuler(a.login(), stageId, id), "Réunion annulée.", flash);
    }

    @PostMapping("/{stageId}/{id}/compte-rendu")
    public String terminer(@PathVariable("stageId") long stageId, @PathVariable("id") long id,
            @RequestParam("texte") String texte, Authentication auth, RedirectAttributes flash) {
        var a = acces(auth, stageId);
        a.lire(id);
        if (texte.isBlank() || texte.length() > 8000) {
            flash.addFlashAttribute("error", "Saisissez un compte rendu de 1 à 8 000 caractères.");
            return "redirect:/enseignant/reunions/" + stageId;
        }
        return retour(stageId, a.service().enregistrerCompteRendu(a.login(), stageId, id, texte.strip()),
                "Compte rendu enregistré.", flash);
    }
}
