package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import com.github.lemeuralex.prediction_depenses.utilisateur.ConnexionRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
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

    private static ResponseEntity<Void> repondreAvecCookie(ResponseCookie cookie) {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
