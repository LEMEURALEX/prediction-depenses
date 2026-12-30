package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import com.github.lemeuralex.prediction_depenses.utilisateur.SuppressionCompteRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurRequest;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurResponse;
import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
class UtilisateurController {

    private final UtilisateurService utilisateurService;
    private final CookieConnexion cookieConnexion;

    /** Sans en-tête Location : aucune URL ne permet de consulter un utilisateur par son id. */
    @PostMapping
    public ResponseEntity<UtilisateurResponse> createUtilisateur(@Valid @RequestBody UtilisateurRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(utilisateurService.createUtilisateur(request));
    }

    @GetMapping("/moi")
    public ResponseEntity<UtilisateurResponse> getUtilisateurConnecte() {
        return ResponseEntity.ok(utilisateurService.getUtilisateurConnecte());
    }

    /** En POST et non en DELETE, car le mot de passe est transmis dans le corps. */
    @PostMapping("/moi/suppression")
    public ResponseEntity<Void> deleteUtilisateurConnecte(@Valid @RequestBody SuppressionCompteRequest request) {
        utilisateurService.deleteUtilisateurConnecte(request);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieConnexion.deleteCookie().toString())
                .build();
    }
}
