package tn.iit.stages.controller.web.admin;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import static tn.iit.stages.controller.web.admin.StagesVue.*;

@Controller
@RequestMapping("/admin/stages")
public class StageController {
    private final Optional<StagesVue> service;

    public StageController(Optional<StagesVue> service) {
        this.service = service;
    }

    private StagesVue dossiers() {
        return service.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Service des stages indisponible"));
    }

    public record Formulaire(
            @NotNull(message="Sélectionnez un étudiant.")
            @Positive(message="Étudiant invalide.") Long etudiantId,
            @NotNull(message="Sélectionnez une entreprise.")
            @Positive(message="Entreprise invalide.") Long entrepriseId,
            @NotBlank(message="Sujet obligatoire.")
            @Size(max=255, message="Le sujet ne doit pas dépasser 255 caractères.") String sujet,
            @Size(max=4000, message="La description ne doit pas dépasser 4 000 caractères.") String description,
            @NotNull(message="Date de début obligatoire.")
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate debut,
            @NotNull(message="Date de fin obligatoire.")
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fin) {}

    private static final int TAILLE = 10;

    public record Filtres(String statut, String entreprise, String encadrant, Integer page) {
        public Filtres {
            statut = statut == null ? "" : statut;
            entreprise = entreprise == null ? "" : entreprise;
            encadrant = encadrant == null ? "" : encadrant;
            page = page == null ? 1 : Math.max(1, page);
        }

        boolean accepte(Ligne s) {
            return (statut.isEmpty() || statut.equals(s.statut()))
                && (entreprise.isEmpty() || entreprise.equals(s.entreprise()))
                && (encadrant.isEmpty() || encadrant.equals(s.encadrant()));
        }
    }

    @GetMapping
    public String liste(@ModelAttribute("f") Filtres f, Model model) {
        if (service.isEmpty()) return "admin/stages/indisponible";
        var toutes = dossiers().stages();
        var lignes = toutes.stream().filter(f::accepte)
                .sorted(java.util.Comparator.comparingLong(Ligne::id)).toList();
        int pages = Math.max(1, (int) Math.ceil(lignes.size() / (double) TAILLE));
        int page = Math.min(f.page(), pages);
        model.addAttribute("stages", lignes.stream().skip((page - 1L) * TAILLE).limit(TAILLE).toList());
        model.addAttribute("total", lignes.size());
        model.addAttribute("page", page);
        model.addAttribute("pages", pages);
        model.addAttribute("societes", toutes.stream().map(Ligne::entreprise)
                .filter(v -> v != null && !v.isBlank()).distinct().sorted().toList());
        model.addAttribute("profs", toutes.stream().map(Ligne::encadrant)
                .filter(v -> v != null && !v.isBlank()).distinct().sorted().toList());
        return "admin/stages/liste";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") long id, @ModelAttribute("f") Filtres f, Model model) {
        if (service.isEmpty()) return "admin/stages/indisponible";
        var stage = dossiers().stages().stream().filter(s -> s.id() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("stage", stage);
        return "admin/stages/detail";
    }

    @GetMapping("/nouveau")
    public String nouveau(@ModelAttribute("stage") Formulaire stage, Model model) {
        return formulaire(model);
    }

    private String formulaire(Model model) {
        model.addAttribute("etudiants", dossiers().etudiantsSansStage());
        model.addAttribute("entreprises", dossiers().entreprises());
        return "admin/stages/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("stage") Formulaire f, BindingResult erreurs,
                        Model model, RedirectAttributes flash) {
        if (erreurs.hasErrors()) {
            model.addAttribute("alerte", "Vérifiez les champs indiqués et les dates.");
            return formulaire(model);
        }
        if (!f.fin().isAfter(f.debut())) {
            model.addAttribute("alerte", "La date de fin doit suivre la date de début.");
            return formulaire(model);
        }
        var resultat = dossiers().creer(new Creation(f.etudiantId(), f.entrepriseId(),
                f.sujet().strip(), f.description(), f.debut(), f.fin()));
        if (resultat != Resultat.OK) {
            model.addAttribute("alerte", resultat == Resultat.DEJA_INSCRIT
                    ? "Cet étudiant a déjà un stage." : "Étudiant ou entreprise indisponible.");
            return formulaire(model);
        }
        flash.addFlashAttribute("success", "Stage créé. Vous pouvez affecter un encadrant.");
        return "redirect:/admin/stages";
    }

    @GetMapping("/{id}/affectation")
    public String affectation(@PathVariable("id") long id, Model model) {
        var ligne = dossiers().stages().stream().filter(s -> s.id() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("stage", ligne);
        model.addAttribute("enseignants", dossiers().enseignants());
        return "admin/stages/affectation";
    }

    @PostMapping("/{id}/affectation")
    public String affecter(@PathVariable("id") long id,
            @RequestParam(value="enseignantId", required=false) Long enseignantId,
            RedirectAttributes flash) {
        if (enseignantId == null || enseignantId <= 0) {
            flash.addFlashAttribute("error", "Sélectionnez un enseignant.");
            return "redirect:/admin/stages/" + id + "/affectation";
        }
        var resultat = dossiers().affecter(id, enseignantId);
        if (resultat == Resultat.COMPLET) {
            flash.addFlashAttribute("error", "Capacité atteinte. Choisissez un autre enseignant.");
            return "redirect:/admin/stages/" + id + "/affectation";
        }
        if (resultat == Resultat.OK) flash.addFlashAttribute("success", "Affectation enregistrée.");
        else flash.addFlashAttribute("error", "Stage ou enseignant indisponible.");
        return "redirect:/admin/stages";
    }
}
