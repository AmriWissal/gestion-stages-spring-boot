package tn.iit.stages.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.iit.stages.config.OpenApiConfig;
import tn.iit.stages.dto.request.AvancementRequest;
import tn.iit.stages.dto.request.DemandeReunionRequest;
import tn.iit.stages.dto.request.LivrableRequest;
import tn.iit.stages.dto.response.AvancementDTO;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.dto.response.LivrableDTO;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.service.AvancementService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.LivrableService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviService;

/**
 * API REST de l'espace étudiant (front CSR).
 * L'identité de l'étudiant provient exclusivement du {@link Principal} Spring Security.
 */
@RestController
@RequestMapping("/api/etudiant")
@RequiredArgsConstructor
@Tag(name = "Espace Étudiant", description = "Endpoints REST utilisés par le front CSR de l'étudiant")
@SecurityRequirement(name = OpenApiConfig.SESSION_SCHEME)
public class EtudiantRestController {

    private final EtudiantService etudiantService;
    private final StageService stageService;
    private final AvancementService avancementService;
    private final LivrableService livrableService;
    private final SuiviService suiviService;

    @Operation(
            summary = "Consulter le profil de l'étudiant connecté",
            description = "Retourne le profil public de l'étudiant authentifié à partir de son "
                    + "Principal Spring Security. Aucun identifiant client n'est accepté.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Profil retourné avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = EtudiantProfilResponse.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Profil étudiant introuvable",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/profil", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EtudiantProfilResponse> getProfil(Principal principal) {
        return ResponseEntity.ok(etudiantService.getProfilByEmail(principal.getName()));
    }

    @Operation(
            summary = "Consulter le stage de l'étudiant connecté",
            description = "Retourne la synthèse du stage actif de l'étudiant authentifié (ou, à défaut, "
                    + "du plus récent), avec les résumés de l'entreprise et de l'encadrant (nullable).")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Stage retourné avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = StageEtudiantResponse.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/stage", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StageEtudiantResponse> getStage(Principal principal) {
        return ResponseEntity.ok(stageService.consulterStagePourEtudiant(principal.getName()));
    }

    @Operation(
            summary = "Lister les étapes du stage de l'étudiant connecté",
            description = "Retourne les étapes ordonnées par rang croissant. "
                    + "Renvoie une liste vide si aucune étape n'est définie.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Étapes retournées avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = EtapeDTO.class)))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/stage/etapes", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<EtapeDTO>> getEtapes(Principal principal) {
        return ResponseEntity.ok(stageService.consulterPourEtudiant(principal.getName()).etapes());
    }

    @Operation(
            summary = "Lister les réunions du stage de l'étudiant connecté",
            description = "Retourne toutes les réunions et demandes de réunion (statuts DEMANDEE, "
                    + "PLANIFIEE, TENUE, ANNULEE, REFUSEE avec motifRefus) par ordre chronologique. "
                    + "Renvoie une liste vide si aucune réunion n'existe.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Réunions retournées avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = ReunionDTO.class)))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/stage/reunions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ReunionDTO>> getReunions(Principal principal) {
        return ResponseEntity.ok(stageService.consulterPourEtudiant(principal.getName()).reunions());
    }

    @Operation(
            summary = "Lister les observations du stage de l'étudiant connecté",
            description = "Retourne les observations et recommandations de l'encadrant de la plus récente "
                    + "à la plus ancienne. Renvoie une liste vide si aucune observation n'existe.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Observations retournées avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = ObservationDTO.class)))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/stage/observations", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ObservationDTO>> getObservations(Principal principal) {
        return ResponseEntity.ok(stageService.consulterPourEtudiant(principal.getName()).observations());
    }

    // ------------------------------------------------------------------ #30 : Livrables et avancements

    @Operation(
            summary = "Lister les livrables du stage de l'étudiant connecté",
            description = "Retourne les livrables déposés avec leur historique d'avancement. "
                    + "Renvoie une liste vide si aucun livrable n'est encore déposé.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Livrables retournés avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = LivrableDTO.class)))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping(value = "/livrables", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LivrableDTO>> getLivrables(Principal principal) {
        return ResponseEntity.ok(stageService.consulterPourEtudiant(principal.getName()).livrables());
    }

    @Operation(
            summary = "Déposer un livrable",
            description = "Ajoute un nouveau livrable au stage en cours de l'étudiant connecté "
                    + "(URL http:// ou https:// obligatoire, étape facultative du même stage).")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Livrable créé avec succès (en-tête Location fourni)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = LivrableDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Données invalides ou stage non actif",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Étape rattachée introuvable dans le stage de l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping(
            value = "/livrables",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LivrableDTO> ajouterLivrable(
            @Valid @RequestBody LivrableRequest request, Principal principal) {
        LivrableDTO created = livrableService.ajouter(request, principal.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(
            summary = "Modifier un livrable",
            description = "Met à jour un livrable appartenant au stage en cours de l'étudiant connecté.")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Livrable mis à jour avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = LivrableDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Données invalides ou stage non actif",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Livrable d'un autre étudiant, rôle insuffisant ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Livrable ou étape introuvable",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PutMapping(
            value = "/livrables/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LivrableDTO> modifierLivrable(
            @PathVariable("id") Long id,
            @Valid @RequestBody LivrableRequest request,
            Principal principal) {
        return ResponseEntity.ok(livrableService.modifier(id, request, principal.getName()));
    }

    @Operation(
            summary = "Supprimer un livrable",
            description = "Supprime un livrable appartenant au stage en cours de l'étudiant connecté "
                    + "ainsi que son historique d'avancement.")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Livrable supprimé avec succès"),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Livrable d'un autre étudiant, rôle insuffisant ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Livrable introuvable",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @DeleteMapping("/livrables/{id}")
    public ResponseEntity<Void> supprimerLivrable(@PathVariable("id") Long id, Principal principal) {
        livrableService.supprimer(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Déclarer l'avancement d'un livrable",
            description = "Enregistre une nouvelle déclaration d'avancement sur un livrable du stage "
                    + "en cours de l'étudiant connecté. Le pourcentage ne peut pas diminuer.")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Avancement déclaré avec succès (en-tête Location fourni)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AvancementDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Données invalides, pourcentage décroissant ou stage non actif",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Livrable d'un autre étudiant, rôle insuffisant ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Livrable introuvable",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping(
            value = "/livrables/{livrableId}/avancements",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AvancementDTO> declarerAvancement(
            @PathVariable("livrableId") Long livrableId,
            @Valid @RequestBody AvancementRequest request,
            Principal principal) {
        AvancementDTO created = avancementService.declarer(livrableId, request, principal.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    // ------------------------------------------------------------------ Déclaration d'une étape

    @Operation(
            summary = "Déclarer une étape terminée",
            description = "Passe l'étape au statut DECLAREE pour que l'encadrant puisse la valider. "
                    + "Une étape rejetée peut être déclarée de nouveau.")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Étape déclarée avec succès",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = EtapeDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Étape déjà déclarée ou validée, ou stage non en cours",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Étape d'un autre étudiant, rôle insuffisant ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Étape introuvable",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping(value = "/etapes/{etapeId}/declaration", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EtapeDTO> declarerEtape(
            @PathVariable("etapeId") Long etapeId, Principal principal) {
        return ResponseEntity.ok(avancementService.declarerEtape(etapeId, principal.getName()));
    }

    // ------------------------------------------------------------------ #48 : Demande de réunion

    @Operation(
            summary = "Demander une réunion à l'encadrant",
            description = "Crée une demande de réunion (statut DEMANDEE) sur le stage en cours de "
                    + "l'étudiant connecté. Une seule demande peut être en attente à la fois.")
    @SecurityRequirement(name = OpenApiConfig.CSRF_SCHEME)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Demande de réunion créée avec succès (en-tête Location fourni)",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ReunionDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Données invalides, créneau passé ou stage non en cours / sans encadrant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentification requise",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Accès refusé (rôle ROLE_ETUDIANT requis) ou jeton CSRF absent/invalide",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Aucun stage associé à l'étudiant",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Une demande de réunion est déjà en attente de réponse",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping(
            value = "/reunions",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReunionDTO> demanderReunion(
            @Valid @RequestBody DemandeReunionRequest request, Principal principal) {
        ReunionDTO created = suiviService.demanderReunion(request, principal.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}
