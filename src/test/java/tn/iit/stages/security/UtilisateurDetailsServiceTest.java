package tn.iit.stages.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import tn.iit.stages.model.entity.Administrateur;
import tn.iit.stages.model.entity.Enseignant;
import tn.iit.stages.model.entity.Etudiant;
import tn.iit.stages.model.entity.Utilisateur;
import tn.iit.stages.repository.UtilisateurRepository;

@ExtendWith(MockitoExtension.class)
class UtilisateurDetailsServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private UtilisateurDetailsService detailsService;

    private <T extends Utilisateur> T init(T user, String email) {
        user.setNom("Test");
        user.setPrenom("Alice");
        user.setEmail(email);
        user.setMotDePasse("$2a$10$hashedPasswordValue");
        return user;
    }

    @Test
    void chargeAdministrateurAvecRoleAdmin() {
        Administrateur admin = init(new Administrateur(), "admin@iit.tn");
        when(utilisateurRepository.findByEmail("admin@iit.tn")).thenReturn(Optional.of(admin));

        UserDetails details = detailsService.loadUserByUsername("admin@iit.tn");

        assertThat(details.getUsername()).isEqualTo("admin@iit.tn");
        assertThat(details.getPassword()).isEqualTo(admin.getMotDePasse());
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void chargeEnseignantAvecRoleEnseignant() {
        Enseignant enseignant = init(new Enseignant(), "prof@iit.tn");
        when(utilisateurRepository.findByEmail("prof@iit.tn")).thenReturn(Optional.of(enseignant));

        UserDetails details = detailsService.loadUserByUsername("prof@iit.tn");

        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ENSEIGNANT");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void chargeEtudiantAvecRoleEtudiant() {
        Etudiant etudiant = init(new Etudiant(), "etudiant@iit.tn");
        etudiant.setMatricule("IIT-2026-01");
        when(utilisateurRepository.findByEmail("etudiant@iit.tn")).thenReturn(Optional.of(etudiant));

        UserDetails details = detailsService.loadUserByUsername("etudiant@iit.tn");

        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ETUDIANT");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void normaliseEmailAvantRecherche() {
        Etudiant etudiant = init(new Etudiant(), "etudiant@iit.tn");
        etudiant.setMatricule("IIT-2026-02");
        when(utilisateurRepository.findByEmail("etudiant@iit.tn")).thenReturn(Optional.of(etudiant));

        UserDetails details = detailsService.loadUserByUsername("  Etudiant@IIT.TN ");

        verify(utilisateurRepository).findByEmail("etudiant@iit.tn");
        assertThat(details.getUsername()).isEqualTo("etudiant@iit.tn");
    }

    @Test
    void compteDesactiveEstMarqueDisabled() {
        Etudiant etudiant = init(new Etudiant(), "inactif@iit.tn");
        etudiant.setMatricule("IIT-2026-03");
        etudiant.desactiver();
        when(utilisateurRepository.findByEmail("inactif@iit.tn")).thenReturn(Optional.of(etudiant));

        UserDetails details = detailsService.loadUserByUsername("inactif@iit.tn");

        assertThat(details.isEnabled()).isFalse();
    }

    @Test
    void emailInconnuLeveUsernameNotFoundException() {
        when(utilisateurRepository.findByEmail("inconnu@iit.tn")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> detailsService.loadUserByUsername("inconnu@iit.tn"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void emailNullLeveUsernameNotFoundException() {
        when(utilisateurRepository.findByEmail("")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> detailsService.loadUserByUsername(null))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
