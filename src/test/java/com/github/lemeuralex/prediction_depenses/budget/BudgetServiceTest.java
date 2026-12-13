package com.github.lemeuralex.prediction_depenses.budget;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BudgetServiceTest {

    private final BudgetService service = new BudgetService();

    @Nested
    class GetRepartitionTest {
        @Test
        void repartition() {
            Repartition repartition = service.getRepartition(new BigDecimal("2000"));

            assertThat(repartition.besoin()).isEqualTo(new BigDecimal("1000.00"));
            assertThat(repartition.envie()).isEqualTo(new BigDecimal("600.00"));
            assertThat(repartition.epargne()).isEqualTo(new BigDecimal("400.00"));
        }

        @Test
        void gestion_centimes() {
            Repartition repartition = service.getRepartition(new BigDecimal("2150.50"));

            assertThat(repartition.besoin()).isEqualTo(new BigDecimal("1075.25"));
            assertThat(repartition.envie()).isEqualTo(new BigDecimal("645.15"));
            assertThat(repartition.epargne()).isEqualTo(new BigDecimal("430.10"));
        }

        @Test
        void gestion_arrondi() {
            // 0.05 * 0.5 = 0.025 -> HALF_EVEN donne 0.02 (HALF_UP donnerait 0.03)
            Repartition repartition = service.getRepartition(new BigDecimal("0.05"));

            assertThat(repartition.besoin()).isEqualTo(new BigDecimal("0.02"));
        }

        @Test
        void somme_egale_revenu() {
            // 500.005 / 300.003 / 200.002 arrondis séparément donnent 1000.00 : un centime perdu
            BigDecimal revenu = new BigDecimal("1000.01");
            Repartition repartition = service.getRepartition(revenu);

            BigDecimal somme = repartition.besoin().add(repartition.envie()).add(repartition.epargne());
            assertThat(somme).isEqualByComparingTo(revenu);
        }
    }
}
