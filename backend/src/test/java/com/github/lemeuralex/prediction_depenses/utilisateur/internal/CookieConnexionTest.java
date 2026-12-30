package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.mock.env.MockEnvironment;

class CookieConnexionTest {

    @Nested
    class Accepte {

        @Test
        void secure_active() {
            assertThat(new CookieConnexion(true).createCookie("jeton").isSecure())
                    .isTrue();
        }

        @Test
        void secure_desactive_en_local() {
            assertThat(new CookieConnexion(false).createCookie("jeton").isSecure())
                    .isFalse();
        }

        @Test
        void secure_active_par_defaut_sans_variable_d_environnement() throws IOException {
            String propriete = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"))
                    .getProperty("connexion.cookie-secure");

            assertThat(new MockEnvironment().resolveRequiredPlaceholders(propriete))
                    .isEqualTo("true");
        }
    }
}
