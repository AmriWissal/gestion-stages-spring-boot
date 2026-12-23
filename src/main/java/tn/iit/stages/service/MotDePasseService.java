package tn.iit.stages.service;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.iit.stages.exception.RegleMetierException;

/** Contrôle et hache un nouveau mot de passe. */
@Service
@RequiredArgsConstructor
public class MotDePasseService {

    /** Limite de BCrypt. */
    private static final int OCTETS_MAX = 72;

    private final PasswordEncoder encodeur;

    public String hacher(String motDePasse) {
        if (motDePasse == null || motDePasse.isBlank()) {
            throw new RegleMetierException("Le mot de passe est obligatoire.");
        }
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > OCTETS_MAX) {
            throw new RegleMetierException("Le mot de passe est trop long.");
        }
        return encodeur.encode(motDePasse);
    }
}
