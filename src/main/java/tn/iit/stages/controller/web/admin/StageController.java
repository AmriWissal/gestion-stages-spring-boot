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
            @NotNull @Positive Long etudiantId,
            @NotNull @Positive Long entrepriseId,
            @NotBlank @Size(max=255) String sujet,
            @Size(max=4000) String description,
            @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate debut,
            @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate fin) {}

    @GetMapping
    public String liste(Model model) {
        if (service.isEmpty()) return "admin/stages/indisponible";
        model.addAttribute("stages", dossiers().stages());
        return "admin/stages/liste";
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
        if (f.fin().isBefore(f.debut())) {
            model.addAttribute("alerte", "La date de fin précède la date de début.");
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
