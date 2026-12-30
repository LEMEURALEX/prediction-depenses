package com.github.lemeuralex.prediction_depenses.commun.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.lemeuralex.prediction_depenses.commun.TropDeTentativesException;
import java.time.Duration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;

class GestionnaireErreursTest {

    @Nested
    class Accepte {

        @ParameterizedTest
        @CsvSource({"PT0.001S, 1", "PT1S, 1", "PT1.001S, 2", "PT15M, 900"})
        void attente_arrondie_a_seconde_superieure(Duration attente, String secondes) {
            var reponse = new GestionnaireErreurs().gererTropDeTentatives(new TropDeTentativesException(attente));

            assertThat(reponse.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo(secondes);
        }
    }
}
