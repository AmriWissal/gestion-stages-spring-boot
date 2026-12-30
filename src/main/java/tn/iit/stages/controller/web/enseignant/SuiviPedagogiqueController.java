package tn.iit.stages.controller.web.enseignant;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import static tn.iit.stages.controller.web.enseignant.SuiviPedagogiqueVue.*;

@Controller
@RequestMapping("/enseignant")
public class SuiviPedagogiqueController {
    private final Optional<SuiviPedagogiqueVue> service;

    public SuiviPedagogiqueController(Optional<SuiviPedagogiqueVue> service) {
        this.service = service;
    }

    private SuiviPedagogiqueVue suivi() {
        return service.orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private String login(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ENSEIGNANT".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return auth.getName();
    }

    @PostMapping("/etapes/{id}/valider")
    public String valider(@PathVariable("id") long id, Authentication auth,
            @RequestParam("confirmation") boolean confirmation, RedirectAttributes flash) {
        String enseignant = login(auth);
        if (!confirmation) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return retour(suivi().validerEtape(id, enseignant), "Étape validée.", flash);
    }

    @PostMapping("/stages/{id}/observations")
    public String ajouter(@PathVariable("id") long id, Authentication auth,
            @RequestParam("type") Type type, @RequestParam("contenu") String contenu,
            RedirectAttributes flash) {
        String enseignant = login(auth);
        if (contenu.isBlank() || contenu.length() > 4000) {
            flash.addFlashAttribute("error", "Saisissez un texte de 1 à 4 000 caractères.");
            return "redirect:/enseignant/stages/" + id;
        }
        var resultat = suivi().ajouter(id, enseignant, type, contenu.strip());
        return retour(resultat, type == Type.OBSERVATION
                ? "Observation enregistrée." : "Recommandation enregistrée.", flash);
    }

    private String retour(Resultat resultat, String succes, RedirectAttributes flash) {
        String message = switch (resultat.code()) {
            case INTERDIT -> throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            case ABSENT -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            case DEJA_VALIDEE -> "Cette étape est déjà validée.";
            case PRECEDENTE -> "Validez d’abord l’étape précédente.";
            case NON_DECLAREE -> "Cette étape doit être déclarée avant validation.";
            case INVALIDE -> "Cette opération est indisponible. Vérifiez le dossier.";
            case OK -> succes;
        };
        flash.addFlashAttribute(resultat.code() == Code.OK ? "success" : "error", message);
        return "redirect:/enseignant/stages/" + resultat.stageId();
    }
}
