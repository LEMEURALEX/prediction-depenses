package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

class ConfigurationJetonTest {

    private final ApplicationContextRunner application =
            new ApplicationContextRunner().withUserConfiguration(ConfigurationJeton.class);

    @Nested
    class Accepte {

        @ParameterizedTest
        // 16 caractères de 2 octets : le minimum porte sur les octets
        @ValueSource(strings = {"abcdefghijklmnopqrstuvwxyz012345", "éééééééééééééééé"})
        void cle_de_32_octets(String secret) {
            application
                    .withPropertyValues("connexion.jwt-secret=" + secret)
                    .run(contexte -> assertThat(contexte)
                            .hasNotFailed()
                            .hasSingleBean(JwtEncoder.class)
                            .hasSingleBean(JwtDecoder.class));
        }
    }

    @Nested
    class Refuse {

        @Test
        void cle_absente() {
            verifierRefus("");
        }

        @Test
        void cle_de_31_octets_sans_la_reveler() {
            String secret = "abcdefghijklmnopqrstuvwxyz01234";

            assertThat(verifierRefus(secret)).hasStackTraceContaining("JWT_SECRET");
            assertThat(verifierRefus(secret).toString()).doesNotContain(secret);
        }
    }

    private Throwable verifierRefus(String secret) {
        Throwable[] echec = new Throwable[1];
        application.withPropertyValues("connexion.jwt-secret=" + secret).run(contexte -> {
            assertThat(contexte).hasFailed();
            echec[0] = contexte.getStartupFailure();
        });
        assertThat(echec[0])
                .rootCause()
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("JWT_SECRET est absent ou trop court : 32 octets minimum");
        return echec[0];
    }
}
