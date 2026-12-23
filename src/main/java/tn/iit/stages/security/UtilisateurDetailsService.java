package tn.iit.stages.security;

import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import tn.iit.stages.model.entity.Utilisateur;
import tn.iit.stages.repository.UtilisateurRepository;

/**
 * Charge un compte {@link Utilisateur} par son adresse e-mail pour Spring Security.
 */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurDetailsService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String email = username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Aucun utilisateur trouvé pour l'adresse e-mail : " + email));

        return User.withUsername(utilisateur.getEmail())
                .password(utilisateur.getMotDePasse())
                .authorities(toAuthority(utilisateur))
                .disabled(!utilisateur.isActif())
                .build();
    }

    private static String toAuthority(Utilisateur utilisateur) {
        String roleName = utilisateur.getRole().name();
        return roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
    }
}
