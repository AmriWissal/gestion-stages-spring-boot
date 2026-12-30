package tn.iit.stages.controller.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RedirectionController.class)
class RedirectionControllerTest {

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @CsvSource({"ADMIN,/admin", "ENSEIGNANT,/enseignant", "ETUDIANT,/etudiant/index.html"})
    void accueilSelonLeRole(String role, String accueil) throws Exception {
        mvc.perform(get("/").with(user("test").roles(role))).andExpect(redirectedUrl(accueil));
    }
}
