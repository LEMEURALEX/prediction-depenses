package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.github.lemeuralex.prediction_depenses.commun.TropDeTentativesException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LimiteEssaisTest {

    private static final String ALICE = "alice@exemple.fr";
    private static final Instant DEBUT = Instant.parse("2026-12-30T10:00:00Z");

    private final Clock horloge = mock(Clock.class);
    private final LimiteEssais limite = new LimiteEssais(horloge);

    @BeforeEach
    void demarrerHorloge() {
        reglerHorloge(Duration.ZERO);
    }

    @Nested
    class Accepte {

        @Test
        void cinq_essais() {
            assertThatCode(() -> essayer(ALICE, 5)).doesNotThrowAnyException();
        }

        @Test
        void autre_email_apres_limite_atteinte() {
            essayer(ALICE, 5);

            assertThatCode(() -> essayer("bob@exemple.fr", 1)).doesNotThrowAnyException();
        }

        @Test
        void cinq_nouveaux_essais_apres_15_minutes() {
            essayer(ALICE, 5);
            reglerHorloge(Duration.ofMinutes(15));

            assertThatCode(() -> essayer(ALICE, 5)).doesNotThrowAnyException();
        }

        @Test
        void cinq_nouveaux_essais_apres_reinitialisation() {
            essayer(ALICE, 5);
            limite.reinitialiser(ALICE);

            assertThatCode(() -> essayer(ALICE, 5)).doesNotThrowAnyException();
        }

        @Test
        void plus_ancien_email_oublie_quand_memoire_pleine() {
            essayer(ALICE, 5);
            IntStream.range(0, LimiteEssais.EMAILS_MAX).forEach(i -> essayer("email" + i, 1));

            assertThatCode(() -> essayer(ALICE, 1)).doesNotThrowAnyException();
        }
    }

    @Nested
    class Refuse {

        @Test
        void sixieme_essai() {
            essayer(ALICE, 5);

            verifierRefus(Duration.ofMinutes(15));
        }

        @Test
        void essai_une_seconde_avant_fin_sans_prolongation() {
            essayer(ALICE, 5);
            reglerHorloge(Duration.ofMinutes(10));
            verifierRefus(Duration.ofMinutes(5));

            reglerHorloge(Duration.ofMinutes(15).minusSeconds(1));
            verifierRefus(Duration.ofSeconds(1));
        }

        @Test
        void sixieme_essai_avec_memoire_presque_pleine() {
            essayer(ALICE, 5);
            IntStream.range(0, LimiteEssais.EMAILS_MAX - 1).forEach(i -> essayer("email" + i, 1));

            verifierRefus(Duration.ofMinutes(15));
        }
    }

    private void reglerHorloge(Duration ecoulee) {
        given(horloge.instant()).willReturn(DEBUT.plus(ecoulee));
    }

    private void essayer(String email, int nombre) {
        IntStream.range(0, nombre).forEach(i -> limite.enregistrerEssai(email));
    }

    private void verifierRefus(Duration attente) {
        assertThatThrownBy(() -> limite.enregistrerEssai(ALICE))
                .isInstanceOfSatisfying(
                        TropDeTentativesException.class,
                        exception -> assertThat(exception.getAttente()).isEqualTo(attente));
    }
}
