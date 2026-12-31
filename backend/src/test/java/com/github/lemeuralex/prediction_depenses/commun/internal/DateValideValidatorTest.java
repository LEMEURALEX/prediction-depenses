package com.github.lemeuralex.prediction_depenses.commun.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DateValideValidatorTest {

    private final DateValideValidator validator = new DateValideValidator();

    @Nested
    class Accepte {

        @ParameterizedTest
        @ValueSource(strings = {"2000-01-01", "2100-12-31"})
        void date_limite(LocalDate date) {
            assertThat(validator.isValid(date, null)).isTrue();
        }

        @Test
        void date_absente() {
            assertThat(validator.isValid(null, null)).isTrue();
        }
    }

    @Nested
    class Refuse {

        @ParameterizedTest
        @ValueSource(strings = {"1999-12-31", "2101-01-01", "+999999999-12-31"})
        void date_hors_plage(LocalDate date) {
            assertThat(validator.isValid(date, null)).isFalse();
        }
    }
}
