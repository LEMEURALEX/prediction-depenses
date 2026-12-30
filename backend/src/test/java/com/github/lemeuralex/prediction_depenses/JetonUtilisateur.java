package com.github.lemeuralex.prediction_depenses;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/** Jeton d'un utilisateur, signé directement pour ne pas passer par la connexion. */
final class JetonUtilisateur {

    /** Aussi lointaine que nécessaire pour ne pas dépendre de la date du jour. */
    static final Instant EXPIRATION_FUTURE = Instant.parse("2100-01-01T00:00:00Z");

    private JetonUtilisateur() {}

    static Cookie cookieJetonValide(JwtEncoder encodeur, Long idUtilisateur) {
        return cookieJeton(signer(encodeur, idUtilisateur, EXPIRATION_FUTURE));
    }

    static Cookie cookieJeton(String valeur) {
        return new Cookie("JETON", valeur);
    }

    static String signer(JwtEncoder encodeur, Long idUtilisateur, Instant expiration) {
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(idUtilisateur.toString())
                .issuedAt(expiration.minus(Duration.ofHours(1)))
                .expiresAt(expiration)
                .build();
        return encodeur.encode(JwtEncoderParameters.from(contenu)).getTokenValue();
    }
}
