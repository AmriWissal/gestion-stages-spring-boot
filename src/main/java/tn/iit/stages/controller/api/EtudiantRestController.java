package tn.iit.stages.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.config.OpenApiConfig;
import tn.iit.stages.dto.response.EtudiantProfilResponse;
import tn.iit.stages.service.EtudiantService;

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
}
