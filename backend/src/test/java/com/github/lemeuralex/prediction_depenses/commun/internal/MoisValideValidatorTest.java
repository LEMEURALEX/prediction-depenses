package com.github.lemeuralex.prediction_depenses.commun.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoisValideValidatorTest {

    private final MoisValideValidator validator = new MoisValideValidator();

    @Nested
    class Accepte {

        @ParameterizedTest
        @ValueSource(strings = {"2000-01", "2100-12"})
        void mois_limite(String mois) {
            assertThat(validator.isValid(YearMonth.parse(mois), null)).isTrue();
        }

        @Test
        void mois_absent() {
            assertThat(validator.isValid(null, null)).isTrue();
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12", "2101-01", "+999999999-01"})
        void mois_hors_plage(String mois) {
            assertThat(validator.isValid(YearMonth.parse(mois), null)).isFalse();
        }
    }
}
