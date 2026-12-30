package com.github.lemeuralex.prediction_depenses.budget.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.lemeuralex.prediction_depenses.budget.BudgetMensuel;
import com.github.lemeuralex.prediction_depenses.budget.Repartition;
import com.github.lemeuralex.prediction_depenses.mouvement.Categorie;
import com.github.lemeuralex.prediction_depenses.mouvement.MouvementResponse;
import com.github.lemeuralex.prediction_depenses.mouvement.Recurrence;
import com.github.lemeuralex.prediction_depenses.mouvement.Sens;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CalculBudgetTest {

    private static final YearMonth DECEMBRE = YearMonth.of(2026, 12);

    @Nested
    class CalculateRepartition {

        @Nested
        class Accepte {

            @Test
            void revenu_entier() {
                assertThat(CalculBudget.calculateRepartition(new BigDecimal("2000")))
                        .isEqualTo(repartition("1000.00", "600.00", "400.00"));
            }

            @Test
            void revenu_avec_centimes() {
                assertThat(CalculBudget.calculateRepartition(new BigDecimal("2150.50")))
                        .isEqualTo(repartition("1075.25", "645.15", "430.10"));
            }

            @Test
            void arrondi_half_even() {
                // 0.05 * 0.5 = 0.025 -> HALF_EVEN donne 0.02 (HALF_UP donnerait 0.03)
                Repartition repartition = CalculBudget.calculateRepartition(new BigDecimal("0.05"));

                assertThat(repartition.besoin()).isEqualTo(new BigDecimal("0.02"));
            }

            @Test
            void somme_egale_revenu() {
                // 500.005 / 300.003 / 200.002 arrondis séparément donnent 1000.00 : un centime perdu
                BigDecimal revenu = new BigDecimal("1000.01");

                assertThat(CalculBudget.calculateRepartition(revenu).total()).isEqualTo(revenu);
            }
        }
    }

    @Nested
    class CalculateBudgetMensuel {

        @Nested
        class Accepte {

            @Test
            void mois_type() {
                BudgetMensuel budget = calculer(
                        entree("2000"),
                        depense("650", Categorie.BESOIN),
                        depense("45", Categorie.ENVIE),
                        depense("200", Categorie.EPARGNE));

                assertThat(budget)
                        .isEqualTo(new BudgetMensuel(
                                DECEMBRE,
                                new BigDecimal("2000.00"),
                                repartition("1000.00", "600.00", "400.00"),
                                repartition("650.00", "45.00", "200.00"),
                                repartition("350.00", "555.00", "200.00"),
                                new BigDecimal("1105.00")));
            }

            @Test
            void mois_sans_mouvement() {
                Repartition zero = repartition("0.00", "0.00", "0.00");

                assertThat(calculer())
                        .isEqualTo(new BudgetMensuel(
                                DECEMBRE, new BigDecimal("0.00"), zero, zero, zero, new BigDecimal("0.00")));
            }

            @Test
            void depenses_sans_revenu() {
                BudgetMensuel budget = calculer(
                        depense("650", Categorie.BESOIN),
                        depense("45", Categorie.ENVIE),
                        depense("200", Categorie.EPARGNE));

                assertThat(budget.revenus()).isEqualTo(new BigDecimal("0.00"));
                assertThat(budget.cible()).isEqualTo(repartition("0.00", "0.00", "0.00"));
                assertThat(budget.ecart()).isEqualTo(repartition("-650.00", "-45.00", "-200.00"));
                assertThat(budget.reste()).isEqualTo(new BigDecimal("-895.00"));
            }

            @Test
            void plusieurs_revenus() {
                BudgetMensuel budget = calculer(entree("2000"), entree("150.50"));

                assertThat(budget.revenus()).isEqualTo(new BigDecimal("2150.50"));
                assertThat(budget.cible()).isEqualTo(repartition("1075.25", "645.15", "430.10"));
            }

            @Test
            void plusieurs_depenses_de_meme_categorie() {
                BudgetMensuel budget =
                        calculer(depense("650.10", Categorie.BESOIN), depense("80.25", Categorie.BESOIN));

                assertThat(budget.reel()).isEqualTo(repartition("730.35", "0.00", "0.00"));
            }

            @Test
            void montants_avec_centimes() {
                // besoin 500.005 -> 500.00 (HALF_UP donnerait 500.01), l'épargne reçoit le centime restant
                BudgetMensuel budget = calculer(entree("999.99"), entree("0.02"), depense("500.01", Categorie.BESOIN));

                assertThat(budget.cible()).isEqualTo(repartition("500.00", "300.00", "200.01"));
                assertThat(budget.cible().total()).isEqualTo(budget.revenus());
                assertThat(budget.ecart()).isEqualTo(repartition("-0.01", "300.00", "200.01"));
                assertThat(budget.reste()).isEqualTo(new BigDecimal("500.00"));
            }
        }
    }

    private static BudgetMensuel calculer(MouvementResponse... mouvements) {
        return CalculBudget.calculateBudgetMensuel(DECEMBRE, List.of(mouvements));
    }

    private static MouvementResponse entree(String montant) {
        return mouvement(montant, Sens.ENTREE, null);
    }

    private static MouvementResponse depense(String montant, Categorie categorie) {
        return mouvement(montant, Sens.DEPENSE, categorie);
    }

    private static MouvementResponse mouvement(String montant, Sens sens, Categorie categorie) {
        return new MouvementResponse(
                1L,
                "libellé",
                new BigDecimal(montant),
                sens,
                Recurrence.PONCTUEL,
                categorie,
                LocalDate.of(2026, 12, 15),
                null);
    }

    private static Repartition repartition(String besoin, String envie, String epargne) {
        return new Repartition(new BigDecimal(besoin), new BigDecimal(envie), new BigDecimal(epargne));
    }
}
