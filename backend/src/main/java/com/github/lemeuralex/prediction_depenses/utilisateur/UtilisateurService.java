package com.github.lemeuralex.prediction_depenses.utilisateur;

import com.github.lemeuralex.prediction_depenses.utilisateur.internal.Utilisateur;
import com.github.lemeuralex.prediction_depenses.utilisateur.internal.UtilisateurRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UtilisateurService {

    private static final Duration DUREE_BLOCAGE = Duration.ofMinutes(15);

    /** Le domaine {@code .invalid} est réservé : cette adresse n'appartient à personne. */
    private static final String EMAIL_DEMONSTRATION = "demonstration@prediction-depenses.invalid";

    private static final int OCTETS_MOT_DE_PASSE_DEMONSTRATION = 32;

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock horloge;
    private final boolean demonstrationActive;
    private final SecureRandom generateurAleatoire = new SecureRandom();

    /** Comparée au mot de passe saisi quand l'email est inconnu. */
    private final String empreinteFactice;

    public UtilisateurService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            Clock horloge,
            @Value("${demonstration.active}") boolean demonstrationActive) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.horloge = horloge;
        this.demonstrationActive = demonstrationActive;
        this.empreinteFactice = calculerEmpreinte("mot de passe factice");
    }

    @Transactional
    public UtilisateurResponse createUtilisateur(UtilisateurRequest request) {
        Utilisateur utilisateur = new Utilisateur(request.email(), calculerEmpreinte(request.motDePasse()));

        // Email déjà utilisé : refusé par la contrainte d'unicité, même pour deux requêtes simultanées
        utilisateurRepository.save(utilisateur);

        return UtilisateurResponse.from(utilisateur);
    }

    /**
     * Vérifie les identifiants et renvoie l'id de l'utilisateur.
     *
     * <p>Email inconnu, mauvais mot de passe et compte bloqué sont indiscernables : même exception, et une comparaison
     * BCrypt dans tous les cas, car sa durée suffirait à révéler les emails inscrits.
     */
    // Sans noRollbackFor, l'exception annulerait l'enregistrement de l'échec
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Long authentifier(ConnexionRequest request) {
        Utilisateur utilisateur =
                utilisateurRepository.findByEmail(request.email()).orElse(null);
        String empreinte = utilisateur == null ? empreinteFactice : utilisateur.getMotDePasse();
        boolean motDePasseCorrect = passwordEncoder.matches(request.motDePasse(), empreinte);

        if (utilisateur == null || !motDePasseCorrect) {
            enregistrerEchec(request.email());
            throw identifiantsInvalides();
        }
        // Utilisateur lu en base : son id est toujours renseigné
        Long id = Objects.requireNonNull(utilisateur.getId());
        if (utilisateurRepository.reinitialiserEssais(id, horloge.instant()) == 0) {
            throw identifiantsInvalides();
        }
        return id;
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
        return UtilisateurResponse.from(getUtilisateur(getIdUtilisateurConnecte()));
    }

    /** Refuse un jeton encore valide dont le compte est supprimé. Un blocage ne coupe pas les sessions ouvertes. */
    @Transactional(readOnly = true)
    public void verifierCompteExistant(Long id) {
        if (!utilisateurRepository.existsById(id)) {
            throw compteIndisponible();
        }
    }

    /** Supprime le compte connecté et toutes ses données, après confirmation par le mot de passe. */
    // Sans noRollbackFor, l'exception annulerait l'enregistrement de l'échec
    @Transactional(noRollbackFor = AccessDeniedException.class)
    public void deleteUtilisateurConnecte(SuppressionCompteRequest request) {
        Long id = getIdUtilisateurConnecte();
        Utilisateur utilisateur = getUtilisateur(id);

        if (!passwordEncoder.matches(request.motDePasse(), utilisateur.getMotDePasse())) {
            enregistrerEchec(utilisateur.getEmail());
            throw suppressionRefusee();
        }
        if (utilisateurRepository.deleteUtilisateurById(id, horloge.instant()) == 0) {
            // Compte bloqué, ou déjà supprimé par une requête simultanée
            throw utilisateurRepository.existsById(id) ? suppressionRefusee() : compteIndisponible();
        }
    }

    /**
     * Crée le compte de démonstration s'il n'existe pas, lui donne un nouveau mot de passe que personne ne connaît, et
     * renvoie son id.
     */
    @Transactional
    public Long preparerCompteDemonstration() {
        String empreinte = calculerEmpreinte(createMotDePasseAleatoire());
        Utilisateur compte =
                utilisateurRepository.findByEmail(EMAIL_DEMONSTRATION).orElse(null);
        if (compte == null) {
            compte = utilisateurRepository.save(new Utilisateur(EMAIL_DEMONSTRATION, empreinte));
        } else {
            // Pas de save() : Hibernate enregistre le changement à la fin de la transaction
            compte.updateMotDePasse(empreinte);
        }
        return Objects.requireNonNull(compte.getId());
    }

    public void verifierDemonstrationActive() {
        if (!demonstrationActive) {
            throw new DemonstrationIndisponibleException();
        }
    }

    /** Sans mot de passe ni contrôle du blocage : des échecs de connexion ne ferment pas la démonstration. */
    @Transactional(readOnly = true)
    public Long getIdCompteDemonstration() {
        verifierDemonstrationActive();
        return utilisateurRepository
                .findByEmail(EMAIL_DEMONSTRATION)
                .map(Utilisateur::getId)
                .orElseThrow(DemonstrationIndisponibleException::new);
    }

    private String createMotDePasseAleatoire() {
        byte[] octets = new byte[OCTETS_MOT_DE_PASSE_DEMONSTRATION];
        generateurAleatoire.nextBytes(octets);
        return Base64.getEncoder().encodeToString(octets);
    }

    private void enregistrerEchec(String email) {
        Instant maintenant = horloge.instant();
        utilisateurRepository.enregistrerEchec(email, maintenant, maintenant.plus(DUREE_BLOCAGE));
    }

    private Utilisateur getUtilisateur(Long id) {
        return utilisateurRepository.findById(id).orElseThrow(UtilisateurService::compteIndisponible);
    }

    /** Même réponse que tout autre accès refusé : ni le mauvais mot de passe ni le blocage ne sont révélés. */
    private static AccessDeniedException suppressionRefusee() {
        return new AccessDeniedException("Suppression du compte refusée");
    }

    /** Compte supprimé depuis la création du jeton. */
    private static AuthenticationCredentialsNotFoundException compteIndisponible() {
        return new AuthenticationCredentialsNotFoundException("Compte du jeton supprimé");
    }

    private static BadCredentialsException identifiantsInvalides() {
        return new BadCredentialsException("Identifiants invalides");
    }

    private String calculerEmpreinte(String motDePasse) {
        // encode ne renvoie null que pour un mot de passe null
        return Objects.requireNonNull(passwordEncoder.encode(motDePasse));
    }
}
