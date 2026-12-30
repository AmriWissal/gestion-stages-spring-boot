package tn.iit.stages.controller.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

/**
 * Vérifie que la documentation OpenAPI expose uniquement l'API REST ({@code /api/**}).
 * La propriété {@code allow-bean-definition-overriding} contourne uniquement le doublon
 * préexistant {@code passwordEncoder} (PR #71 / #73) sans modifier ces fichiers hors périmètre.
 */
@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiDocsTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void apiDocsExposeUniquementApiRestEtSchemaProfil() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/etudiant/profil']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/stage']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/stage/etapes']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/stage/reunions']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/stage/observations']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/livrables']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/livrables/{id}']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/livrables/{livrableId}/avancements']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/reunions']").exists())
                .andExpect(jsonPath("$.paths['/api/etudiant/reunions'].post.responses['409']").exists())
                .andExpect(jsonPath("$.components.schemas.EtudiantProfilResponse").exists())
                .andExpect(jsonPath("$.components.schemas.StageEtudiantResponse").exists())
                .andExpect(jsonPath("$.components.schemas.EtapeDTO").exists())
                .andExpect(jsonPath("$.components.schemas.ReunionDTO").exists())
                .andExpect(jsonPath("$.components.schemas.DemandeReunionRequest").exists())
                .andExpect(jsonPath("$.components.schemas.ObservationDTO").exists())
                .andExpect(jsonPath("$.components.schemas.AvancementRequest").exists())
                .andExpect(jsonPath("$.components.schemas.AvancementDTO").exists())
                .andExpect(jsonPath("$.components.schemas.LivrableRequest").exists())
                .andExpect(jsonPath("$.components.schemas.LivrableDTO").exists())
                .andExpect(jsonPath("$.info.title").value("API Gestion des stages — IIT"))
                .andExpect(MockMvcResultMatchers.content().string(not(containsString("\"/admin"))))
                .andExpect(MockMvcResultMatchers.content().string(not(containsString("\"/enseignant"))))
                .andExpect(MockMvcResultMatchers.content().string(not(containsString("\"/login\""))));
    }
}
