package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.util.Objects;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    /** Comparée au mot de passe saisi quand l'email est inconnu. */
    private final String empreinteFactice;

    public UtilisateurService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.empreinteFactice = calculateEmpreinte("mot de passe factice");
    }

    @Transactional
    public UtilisateurResponse createUtilisateur(UtilisateurRequest request) {
        Utilisateur utilisateur = new Utilisateur(request.email(), calculateEmpreinte(request.motDePasse()));

        // Email déjà utilisé : refusé par la contrainte d'unicité, même pour deux requêtes simultanées
        utilisateurRepository.save(utilisateur);

        return UtilisateurResponse.from(utilisateur);
    }

    /**
     * Vérifie les identifiants et renvoie l'id de l'utilisateur.
     *
     * <p>Email inconnu et mauvais mot de passe sont indiscernables : même exception, et une comparaison BCrypt dans les
     * deux cas, car sa durée suffirait à révéler les emails inscrits.
     */
    @Transactional(readOnly = true)
    public Long authenticate(ConnexionRequest request) {
        Utilisateur utilisateur =
                utilisateurRepository.findByEmail(request.email()).orElse(null);
        String empreinte = utilisateur == null ? empreinteFactice : utilisateur.getMotDePasse();
        boolean motDePasseCorrect = passwordEncoder.matches(request.motDePasse(), empreinte);

        if (utilisateur == null || !motDePasseCorrect) {
            throw new BadCredentialsException("Identifiants invalides");
        }
        // Utilisateur lu en base : son id est toujours renseigné
        return Objects.requireNonNull(utilisateur.getId());
    }

    /** Id de l'utilisateur de la requête en cours, lu dans son jeton. Destiné aussi aux autres modules. */
    public Long getIdUtilisateurConnecte() {
        // Une requête anonyme a aussi une authentification : seul un jeton vérifié désigne un utilisateur
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jeton) {
            return Long.valueOf(jeton.getName());
        }
        throw new AuthenticationCredentialsNotFoundException("Aucun utilisateur connecté");
    }

    @Transactional(readOnly = true)
    public UtilisateurResponse getUtilisateurConnecte() {
        return utilisateurRepository
                .findById(getIdUtilisateurConnecte())
                .map(UtilisateurResponse::from)
                // Compte supprimé depuis la création du jeton : il faut se reconnecter
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Utilisateur du jeton absent"));
    }

    private String calculateEmpreinte(String motDePasse) {
        // encode ne renvoie null que pour un mot de passe null
        return Objects.requireNonNull(passwordEncoder.encode(motDePasse));
    }
}
