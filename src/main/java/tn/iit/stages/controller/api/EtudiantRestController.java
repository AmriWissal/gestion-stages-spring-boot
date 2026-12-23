package tn.iit.stages.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.config.OpenApiConfig;
import tn.iit.stages.dto.response.EtapeDTO;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.dto.response.ObservationDTO;
import tn.iit.stages.dto.response.ReunionDTO;
import tn.iit.stages.dto.response.StageEtudiantResponse;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;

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
            description = "Retourne les réunions et demandes de réunion par ordre chronologique. "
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
}
