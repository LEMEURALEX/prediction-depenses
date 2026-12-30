package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Crée le JWT d'un utilisateur : son id pour sujet, aucune autre donnée personnelle. */
@Component
@RequiredArgsConstructor
class JetonConnexion {

    static final Duration DUREE = Duration.ofHours(1);

    private final JwtEncoder jwtEncoder;

    String createJeton(Long idUtilisateur) {
        Instant maintenant = Instant.now();
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(idUtilisateur.toString())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(DUREE))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(contenu)).getTokenValue();
    }
}
