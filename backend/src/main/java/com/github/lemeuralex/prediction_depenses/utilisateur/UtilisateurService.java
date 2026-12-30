package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UtilisateurResponse createUtilisateur(UtilisateurRequest request) {
        // encode ne renvoie null que pour un mot de passe null
        String empreinte = Objects.requireNonNull(passwordEncoder.encode(request.motDePasse()));
        Utilisateur utilisateur = new Utilisateur(request.email(), empreinte);

        // Email déjà utilisé : refusé par la contrainte d'unicité, même pour deux requêtes simultanées
        utilisateurRepository.save(utilisateur);

        return UtilisateurResponse.from(utilisateur);
    }
}
