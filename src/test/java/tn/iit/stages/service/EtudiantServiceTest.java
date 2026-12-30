package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tn.iit.stages.dto.form.EtudiantForm;
import tn.iit.stages.exception.DoublonException;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.mapper.EtudiantMapper;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.repository.EtudiantRepository;
import tn.iit.stages.repository.UtilisateurRepository;
import tn.iit.stages.service.impl.EtudiantServiceImpl;

@ExtendWith(MockitoExtension.class)
class EtudiantServiceTest {

    private final BCryptPasswordEncoder encodeur = new BCryptPasswordEncoder(4);

    @Mock EtudiantRepository etudiants;
    @Mock UtilisateurRepository utilisateurs;
    EtudiantService service;

    @BeforeEach
    void preparer() {
        service = new EtudiantServiceImpl(etudiants, utilisateurs, new MotDePasseService(encodeur),
            new EtudiantMapper());
        lenient().when(etudiants.saveAndFlush(any())).thenAnswer(appel -> appel.getArgument(0));
    }

    private EtudiantForm form(String motDePasse) {
        return new EtudiantForm("M1", "Ben Salah", "Inès", " Ines@IIT.tn ", "", "3GL", null, motDePasse);
    }

    private Etudiant enBase() {
        Etudiant etudiant = new Etudiant();
        etudiant.setMotDePasse("ancien");
        when(etudiants.findById(5L)).thenReturn(Optional.of(etudiant));
        return etudiant;
    }

    @Test
    void creationHacheLeMotDePasse() {
        service.creer(form("secret"));

        ArgumentCaptor<Etudiant> enregistre = ArgumentCaptor.forClass(Etudiant.class);
        verify(etudiants).saveAndFlush(enregistre.capture());
        assertThat(encodeur.matches("secret", enregistre.getValue().getMotDePasse())).isTrue();
        assertThat(enregistre.getValue().getEmail()).isEqualTo("ines@iit.tn");
        assertThat(enregistre.getValue().getTelephone()).isNull();
    }

    @Test
    void creationSansMotDePasseRefusee() {
        assertThatThrownBy(() -> service.creer(form(" "))).isInstanceOf(RegleMetierException.class);
        verify(etudiants, never()).saveAndFlush(any());
    }

    @Test
    void motDePasseTropLongRefuse() {
        assertThatThrownBy(() -> service.creer(form("x".repeat(73)))).isInstanceOf(RegleMetierException.class);
    }

    @Test
    void emailEnDoublon() {
        when(utilisateurs.existsByEmail("ines@iit.tn")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(form("secret")))
            .isInstanceOfSatisfying(DoublonException.class, ex -> assertThat(ex.getChamp()).isEqualTo("email"));
        verify(etudiants, never()).saveAndFlush(any());
    }

    @Test
    void matriculeEnDoublon() {
        when(etudiants.existsByMatricule("M1")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(form("secret")))
            .isInstanceOfSatisfying(DoublonException.class, ex -> assertThat(ex.getChamp()).isEqualTo("matricule"));
    }

    @Test
    void modificationSansMotDePasseGardeLAncien() {
        Etudiant etudiant = enBase();

        service.modifier(5L, form(null));

        assertThat(etudiant.getMotDePasse()).isEqualTo("ancien");
        assertThat(etudiant.getNom()).isEqualTo("Ben Salah");
    }

    @Test
    void modificationAvecEmailDUnAutreCompte() {
        Etudiant etudiant = enBase();
        when(utilisateurs.existsByEmailAndIdNot("ines@iit.tn", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.modifier(5L, form(null))).isInstanceOf(DoublonException.class);
        assertThat(etudiant.getNom()).isNull();
    }

    @Test
    void dossierIntrouvable() {
        assertThatThrownBy(() -> service.consulter(9L)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.supprimer(9L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void suppressionRefuseeSiLieAUnStage() {
        enBase();
        doThrow(new DataIntegrityViolationException("clé étrangère")).when(etudiants).flush();

        assertThatThrownBy(() -> service.supprimer(5L)).isInstanceOf(RegleMetierException.class);
    }
}
