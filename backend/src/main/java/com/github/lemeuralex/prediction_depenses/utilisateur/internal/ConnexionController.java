package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import com.github.lemeuralex.prediction_depenses.utilisateur.ConnexionRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class ConnexionController {

    private final UtilisateurService utilisateurService;
    private final JetonConnexion jetonConnexion;
    private final CookieConnexion cookieConnexion;

    /** Le jeton n'est que dans le cookie, jamais dans le corps de la réponse. */
    @PostMapping("/connexion")
    public ResponseEntity<Void> connecter(@Valid @RequestBody ConnexionRequest request) {
        Long idUtilisateur = utilisateurService.authentifier(request);
        return repondreAvecCookie(cookieConnexion.createCookie(jetonConnexion.createJeton(idUtilisateur)));
    }

    /** Le serveur ne garde pas la liste des jetons : copié ailleurs, un jeton survit à la déconnexion jusqu'à expirer. */
    @PostMapping("/deconnexion")
    public ResponseEntity<Void> deconnecter() {
        return repondreAvecCookie(cookieConnexion.deleteCookie());
    }

    /** Même réponse pour tous les refus, compte bloqué ou non : la cause révélerait les emails inscrits. */
    @ExceptionHandler
    ProblemDetail gererIdentifiantsInvalides(BadCredentialsException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Identifiants invalides ou accès bloqué : après plusieurs échecs, contactez un administrateur");
        probleme.setTitle("Authentification refusée");
        return probleme;
    }

    private static ResponseEntity<Void> repondreAvecCookie(ResponseCookie cookie) {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
