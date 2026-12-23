package tn.iit.stages.controller.web.enseignant;

import java.net.URI;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.controller.web.enseignant.DemandesReunionVue.Decision;

@Controller
@RequestMapping("/enseignant/stages/{stageId}/demandes/{id}")
public class EnseignantSuiviController {
    private final Optional<DemandesReunionVue> demandes;
    private final Optional<EncadrementVue> suivi;

    public EnseignantSuiviController(Optional<DemandesReunionVue> demandes, Optional<EncadrementVue> suivi) {
        this.demandes = demandes;
        this.suivi = suivi;
    }

    private String verifier(Authentication auth, long stageId) {
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ENSEIGNANT".equals(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (suivi.isEmpty() || demandes.isEmpty())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        String login = auth.getName();
        if (suivi.get().lister(login).stream().noneMatch(s ->
                s.id() == stageId && login.equals(s.encadrant())))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return login;
    }

    private String retour(long stageId, boolean accueil, RedirectAttributes flash,
                          boolean succes, String message) {
        flash.addFlashAttribute(succes ? "success" : "error", message);
        return accueil ? "redirect:/enseignant" : "redirect:/enseignant/stages/" + stageId;
    }

    private String resultat(Decision decision, long stageId, boolean accueil,
                            RedirectAttributes flash, String succes) {
        String message = switch (decision) {
            case ABSENTE -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            case DEJA_TRAITEE -> "Cette demande a déjà été traitée.";
            case CONFLIT -> "Ce créneau chevauche une autre réunion.";
            case INVALIDE -> "Vérifiez les informations saisies.";
            case OK -> succes;
        };
        return retour(stageId, accueil, flash, decision == Decision.OK, message);
    }

    private boolean lienValide(String lien) {
        try {
            URI uri = URI.create(lien);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getUserInfo() == null;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @PostMapping("/accepter")
    public String accepterDemande(@PathVariable("stageId") long stageId, @PathVariable("id") long id,
            @RequestParam(value="dateHeure", defaultValue="") String dateHeure,
            @RequestParam(value="lieu", defaultValue="") String lieu,
            @RequestParam(value="lienVisio", defaultValue="") String lien,
            @RequestParam(value="accueil", defaultValue="false") boolean accueil,
            Authentication auth, RedirectAttributes flash) {
        String login = verifier(auth, stageId);
        LocalDateTime date;
        try {
            date = LocalDateTime.parse(dateHeure);
        } catch (DateTimeParseException ex) {
            return retour(stageId, accueil, flash, false, "Indiquez une date et une heure valides.");
        }
        if (!date.isAfter(LocalDateTime.now(ZoneId.of("Africa/Tunis"))))
            return retour(stageId, accueil, flash, false, "Choisissez une date dans le futur.");
        lieu = lieu.strip();
        lien = lien.strip();
        if (lieu.isEmpty() && lien.isEmpty())
            return retour(stageId, accueil, flash, false, "Indiquez un lieu ou un lien de visioconférence.");
        if (lieu.length() > 255 || lien.length() > 2048 || (!lien.isEmpty() && !lienValide(lien)))
            return retour(stageId, accueil, flash, false, "Vérifiez le lieu et le lien HTTPS.");
        var decision = demandes.orElseThrow().accepter(login, stageId, id, date, lieu, lien);
        return resultat(decision, stageId, accueil, flash, "Demande acceptée. Réunion planifiée.");
    }

    @PostMapping("/refuser")
    public String refuserDemande(@PathVariable("stageId") long stageId, @PathVariable("id") long id,
            @RequestParam(value="motif", defaultValue="") String motif,
            @RequestParam(value="accueil", defaultValue="false") boolean accueil,
            Authentication auth, RedirectAttributes flash) {
        String login = verifier(auth, stageId);
        if (motif.isBlank() || motif.length() > 2000)
            return retour(stageId, accueil, flash, false, "Saisissez un motif de refus de 1 à 2 000 caractères.");
        var decision = demandes.orElseThrow().refuser(login, stageId, id, motif.strip());
        return resultat(decision, stageId, accueil, flash, "Demande refusée. Motif enregistré.");
    }
}
