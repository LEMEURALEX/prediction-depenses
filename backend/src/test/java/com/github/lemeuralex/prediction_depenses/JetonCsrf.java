package com.github.lemeuralex.prediction_depenses;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import java.util.Arrays;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Jeton CSRF obtenu comme par un navigateur : cookie reçu lors d'une lecture, puis renvoyé en en-tête.
 *
 * <p>Ne pas utiliser {@code csrf()} de Spring Security Test : il remplace la gestion CSRF de l'application dans le
 * contexte Spring, partagé avec les autres classes de test.
 */
public final class JetonCsrf {

    private JetonCsrf() {}

    public static RequestPostProcessor jetonCsrf(MockMvc mockMvc) throws Exception {
        Cookie csrf = mockMvc.perform(get("/actuator/health"))
                .andReturn()
                .getResponse()
                .getCookie("XSRF-TOKEN");
        assertThat(csrf).isNotNull();

        return requete -> {
            Cookie[] presents = requete.getCookies() == null ? new Cookie[0] : requete.getCookies();
            Cookie[] cookies = Arrays.copyOf(presents, presents.length + 1);
            cookies[presents.length] = csrf;
            requete.setCookies(cookies);
            requete.addHeader("X-XSRF-TOKEN", csrf.getValue());
            return requete;
        };
    }
}
