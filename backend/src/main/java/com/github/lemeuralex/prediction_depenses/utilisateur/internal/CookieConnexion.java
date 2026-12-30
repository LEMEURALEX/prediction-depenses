package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Cookie qui transporte le JWT, illisible depuis JavaScript et jamais envoyé depuis un autre site. */
@Component
class CookieConnexion {

    static final String NOM = "JETON";

    private final boolean secure;

    CookieConnexion(@Value("${connexion.cookie-secure}") boolean secure) {
        this.secure = secure;
    }

    ResponseCookie createCookie(String jeton) {
        return buildCookie(jeton, JetonConnexion.DUREE);
    }

    /** Mêmes attributs qu'à la création : sans eux, le navigateur garderait le cookie. */
    ResponseCookie deleteCookie() {
        return buildCookie("", Duration.ZERO);
    }

    private ResponseCookie buildCookie(String valeur, Duration duree) {
        return ResponseCookie.from(NOM, valeur)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/api")
                .maxAge(duree)
                .build();
    }
}
