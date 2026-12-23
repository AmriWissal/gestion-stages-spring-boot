package tn.iit.stages.controller.web.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.controller.web.admin.EtudiantsVue.*;

@Controller
@RequestMapping("/admin/etudiants")
public class EtudiantController {
    private static final String VUES = "admin/etudiants/";
    private static final String LISTE = "redirect:/admin/etudiants";
    private final java.util.Optional<EtudiantsVue> service;

    public EtudiantController(java.util.Optional<EtudiantsVue> dossiers) {
        this.service = dossiers;
    }

    private EtudiantsVue dossiers() {
        return service.orElseThrow(() -> new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Service métier indisponible"));
    }

    @ModelAttribute
    public void verifierRole(HttpServletRequest request) {
        if (!request.isUserInRole("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping
    public String liste(@RequestParam(name="q", defaultValue="") String q,
                        @RequestParam(name="page", defaultValue="0") int page, Model model) {
        model.addAttribute("q", q.strip());
        model.addAttribute("resultats", dossiers().rechercher(q.strip(), PageRequest.of(Math.max(page, 0), 10)));
        return VUES + "liste";
    }

    private Fiche fiche(long id) {
        return dossiers().lire(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") long id, Model model) {
        model.addAttribute("fiche", fiche(id));
        return VUES + "detail";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("saisie", new Saisie("", "", "", "", null));
        return VUES + "formulaire";
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable("id") long id, Model model) {
        Fiche f = fiche(id);
        model.addAttribute("id", id);
        model.addAttribute("saisie", new Saisie(f.matricule(), f.nom(), f.prenom(), f.email(), null));
        return VUES + "formulaire";
    }

    @PostMapping({"", "/{id}/modifier"})
    public String enregistrer(@PathVariable(name="id", required=false) Long id,
                              @Valid @ModelAttribute("saisie") Saisie saisie, BindingResult erreurs,
                              Model model, RedirectAttributes flash) {
        model.addAttribute("id", id);
        if (id == null && (saisie.motDePasse() == null || saisie.motDePasse().isBlank())) {
            erreurs.rejectValue("motDePasse", "obligatoire", "Mot de passe initial obligatoire.");
        }
        if (erreurs.hasErrors()) return VUES + "formulaire";
        Resultat resultat = id == null ? dossiers().creer(saisie) :
            dossiers().modifier(id, new Saisie(saisie.matricule(), saisie.nom(), saisie.prenom(), saisie.email(), null));
        switch (resultat) {
            case EMAIL_PRIS -> erreurs.rejectValue("email", "doublon", "Cette adresse e-mail est déjà utilisée.");
            case MATRICULE_PRIS -> erreurs.rejectValue("matricule", "doublon", "Ce matricule existe déjà.");
            case REFUS -> erreurs.reject("refus", "Enregistrement refusé. Vérifiez le dossier.");
            case ABSENT -> flash.addFlashAttribute("error", "Ce dossier n’existe plus.");
            case OK -> flash.addFlashAttribute("success", id == null ? "Étudiant ajouté." : "Dossier modifié.");
        }
        return erreurs.hasErrors() ? VUES + "formulaire" : LISTE;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable("id") long id,
                            @RequestParam(name="confirmer", defaultValue="false") boolean confirmer,
                            RedirectAttributes flash) {
        if (!confirmer) {
            flash.addFlashAttribute("error", "Suppression non confirmée.");
        } else if (dossiers().supprimer(id) == Resultat.OK) {
            flash.addFlashAttribute("success", "Dossier supprimé.");
        } else {
            flash.addFlashAttribute("error", "Suppression impossible. Vérifiez le dossier et ses affectations.");
        }
        return LISTE;
    }
}
